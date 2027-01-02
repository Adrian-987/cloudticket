package com.cloudticket.service.impl;

import cn.hutool.core.util.DesensitizedUtil;
import com.alibaba.csp.sentinel.Entry;
import com.alibaba.csp.sentinel.SphU;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cloudticket.common.context.BaseContext;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.mapper.*;
import com.cloudticket.pojo.dto.MerchantRefundPageQuery;
import com.cloudticket.pojo.dto.RefundCreateDTO;
import com.cloudticket.pojo.dto.UserRefundPageQuery;
import com.cloudticket.pojo.entity.*;
import com.cloudticket.pojo.enums.OrderStatus;
import com.cloudticket.pojo.enums.OrderType;
import com.cloudticket.pojo.enums.RefundStatus;
import com.cloudticket.pojo.enums.TicketStatus;
import com.cloudticket.pojo.vo.MerchantRefundVO;
import com.cloudticket.pojo.vo.RefundApplyVO;
import com.cloudticket.pojo.vo.RefundAuditVO;
import com.cloudticket.pojo.vo.UserRefundVO;
import com.cloudticket.service.PaymentService;
import com.cloudticket.service.RefundService;
import com.cloudticket.strategy.RefundFeeStrategy;
import com.cloudticket.strategy.RefundFeeStrategyFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@Slf4j
public class RefundServiceImpl extends ServiceImpl<RefundMapper, Refund>  implements RefundService {


    private static final Integer MAX_RETRY=10;


    @Autowired
    OrderMapper orderMapper;

    @Autowired
    TicketMapper ticketMapper;

    @Autowired
    SessionMapper sessionMapper;

    @Autowired
    RefundMapper refundMapper;

    @Autowired
    UserMapper userMapper;

    @Autowired
    RefundFeeStrategyFactory refundFeeStrategyFactory;

    @Autowired
    PaymentService paymentService;

    @Autowired
    RefundSettlementService refundSettlementService;

    @Autowired
    TransactionTemplate transactionTemplate;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RefundApplyVO apply(RefundCreateDTO dto) {
        Long userId= BaseContext.getCurrentId();
        //1.校验订单存在和归属
        Orders order = orderMapper.selectOne(Wrappers.lambdaQuery(Orders.class)
                .eq(Orders::getUserId, userId)
                .eq(Orders::getOrderNo, dto.getOrderNo()));
        if (order==null){
            throw new BaseException("该订单不存在");
        }
        //2.校验订单状态
        int status=order.getStatus();
        if (status != OrderStatus.PAID.getCode() && status != OrderStatus.ISSUED.getCode()) {
            throw new BaseException("该订单状态不可退款");
        }
        //3.校验票状态(全部有效)
        List<Ticket> tickets=ticketMapper.selectList(new LambdaQueryWrapper<Ticket>()
                .eq(Ticket::getOrderId, order.getId()));
        if (tickets.isEmpty()){
            throw new BaseException("该订单没有可退的票");
        }
        boolean success = tickets.stream().anyMatch(t -> {
            return t.getStatus() == TicketStatus.CHECKED.getCode();
        });
        if (success){
            throw new BaseException("该订单中存在已核销的票,不可退款");
        }
        //4.校验退票窗口
        ShowSession session = sessionMapper.selectById(order.getSessionId());
        if (session == null) {
            throw new BaseException("场次不存在");
        }
        // 仅允许在停售前申请退款
        if (LocalDateTime.now().isAfter(session.getSaleEndTime())) {
            throw new BaseException("场次已停售，无法申请退款");
        }
        //5.幂等,防止重复退款
        Long exist =refundMapper.selectCount(new LambdaQueryWrapper<Refund>()
                .eq(Refund::getOrderId, order.getId())
                .in(Refund::getStatus,
                        RefundStatus.WAIT_AUDIT.getCode(),
                        RefundStatus.REFUNDING.getCode(),
                        RefundStatus.REFUNDED.getCode()));
        if (exist != null && exist > 0) {
            throw new BaseException("该订单已有退票申请，请勿重复提交");
        }
        //6.算金额,写库
        User user=userMapper.selectById(userId);
        RefundFeeStrategy refundFeeStrategy = refundFeeStrategyFactory.get(user);
        BigDecimal fee=refundFeeStrategy.calculate(order.getPayAmount());
        BigDecimal amount= order.getPayAmount().subtract(fee);
        Refund refund=Refund.builder()
                .refundNo(generateRefundNo())
                .orderId(order.getId())
                .amount(amount)
                .reason(dto.getReason())
                .status(RefundStatus.WAIT_AUDIT.getCode())
                .build();
        try {
            save(refund);
        } catch (DuplicateKeyException e) {
            throw new BaseException("该退款订单已存在,请勿重复退款");
        }
        return RefundApplyVO.builder().refundNo(refund.getRefundNo())
                .payAmount(order.getPayAmount())
                .fee(fee)
                .refundAmount(amount)
                .status(RefundStatus.WAIT_AUDIT.getCode())
                .statusDesc(RefundStatus.WAIT_AUDIT.getDesc())
                .build();
    }

    @Override
    public RefundAuditVO audit(Long id, Boolean agree, String remark) {
        //1.校验订单状态和归属
        Long merchantId=BaseContext.getCurrentId();
        Refund refund=getById(id);
        if (refund==null){
            throw  new BaseException("该订单不存在");
        }
        Orders order = orderMapper.selectById(refund.getOrderId());
        if (order==null||!order.getMerchantId().equals(merchantId)){
            throw new BaseException("无权处理该订单");
        }
        if (refund.getStatus()!=RefundStatus.WAIT_AUDIT.getCode()){
            throw new BaseException("该退票单已处理");
        }
        transactionTemplate.executeWithoutResult(status->{
            //2.修改退款表数据库
            int newStatus=0;
            if (agree){
                newStatus=RefundStatus.REFUNDING.getCode();
            }else {
                newStatus=RefundStatus.REJECTED.getCode();
            }

            boolean cas = update(new LambdaUpdateWrapper<Refund>()
                    .eq(Refund::getId, id)
                    .eq(Refund::getStatus, RefundStatus.WAIT_AUDIT.getCode())    // ★ 只从 0 出发
                    .set(Refund::getStatus, newStatus)
                    .set(Refund::getAuditBy, merchantId)
                    .set(Refund::getAuditTime, LocalDateTime.now())
                    .set(Refund::getAuditRemark, remark)
                    .set(agree, Refund::getNextRetryTime, LocalDateTime.now().plusMinutes(1))
                    );
            if (!cas){
                throw new BaseException("该订单已被处理");
            }
            // 订单进入退款中：2已出票 / 1已支付 → 6退款中（CAS，防并发）
            if (agree) {
                int o = orderMapper.update(null, new LambdaUpdateWrapper<Orders>()
                        .eq(Orders::getId, order.getId())
                        .in(Orders::getStatus, OrderStatus.PAID.getCode(), OrderStatus.ISSUED.getCode())
                        .set(Orders::getStatus, OrderStatus.REFUNDING.getCode()));
                if (o == 0) {
                    throw new BaseException("订单状态已变化");
                }
            }else {
                ShowSession session = sessionMapper.selectById(order.getSessionId());
                if (LocalDateTime.now().isAfter(session.getSessionEndTime())){
                    orderMapper.update(Wrappers.lambdaUpdate(Orders.class)
                            .eq(Orders::getStatus, OrderStatus.ISSUED.getCode())
                            .eq(Orders::getId,order.getId())
                            .set(Orders::getStatus,OrderStatus.FINISHED.getCode()));
                }
            }
        });

        if(!agree){
            return RefundAuditVO.builder()
                    .refundNo(refund.getRefundNo())
                    .status(RefundStatus.REJECTED.getCode())
                    .statusDesc(RefundStatus.REJECTED.getDesc())
                    .build();
        }

        doRefund(order, refund);
        return RefundAuditVO.builder()
                .refundNo(refund.getRefundNo())
                .status(RefundStatus.REFUNDED.getCode())
                .statusDesc(RefundStatus.REFUNDED.getDesc())
                .build();
    }




    @Override
    public CursorPageResult<MerchantRefundVO> merchantRefundPage(MerchantRefundPageQuery query) {
        Long merchantId=BaseContext.getCurrentId();
        Integer limit = query.getLimit() == null ? 10 : Math.min(query.getLimit(), 50);
        List<MerchantRefundVO> list=refundMapper.merchantPage(merchantId,query.getStatus(), limit + 1,query.getCursor(),query.getShowId(),query.getIsVip());
        Boolean has=false;
        String  nextCursor=null;
        if(list.size()>limit){
            has=true;
            list=list.subList(0,limit);
            nextCursor=String.valueOf(list.get(limit-1).getId());
        }
        list = list.stream().peek(vo -> {
            // 手机号脱敏（判空防 NPE）
            String phone = vo.getUserPhone();
            vo.setUserPhone(phone != null ? DesensitizedUtil.mobilePhone(phone) : null);
            // 状态描述 + 手续费（= 实付 - 实退）
            vo.setStatusDesc(RefundStatus.of(vo.getStatus()).getDesc());
            if (vo.getPayAmount() != null && vo.getRefundAmount() != null) {
                vo.setFee(vo.getPayAmount().subtract(vo.getRefundAmount()));
            }
        }).toList();
        return new CursorPageResult<>(list,nextCursor,has);
    }



    public void markRetry(Refund refund) {
        int next = refund.getRetryCount() + 1;
        boolean giveUp = next >= MAX_RETRY;     // 10
        update(new LambdaUpdateWrapper<Refund>()
                .eq(Refund::getId, refund.getId())
                .eq(Refund::getStatus, RefundStatus.REFUNDING.getCode())
                .set(Refund::getRetryCount, next)
                .set(Refund::getNextRetryTime, LocalDateTime.now().plusMinutes(1))
                .set(giveUp, Refund::getStatus, RefundStatus.REFUND_FAILED.getCode()));
        log.error("退款失败 refundNo={} retry={} giveUp={}", refund.getRefundNo(), next, giveUp);
    }


    public void doRefund(Orders order, Refund refund) {
        try(Entry entry= SphU.entry("alipayRefund")) {
            paymentService.refund(order, refund, refund.getAmount(), refund.getReason());
        }  catch (BlockException e) {                           // 熔断中：不调支付宝
            markRetry(refund);                                 // ★ 必须写 next_retry_time，重试任务才扫得到
            log.warn("支付宝退款熔断降级，转入重试 refundNo={}", refund.getRefundNo());
            throw new BaseException("退款处理中，请稍后查看进度");
        } catch (Exception e) {
            markRetry(refund);                                    // ★ 支付宝任何失败都在这里记
            throw new BaseException("退款失败，已进入重试：" + e.getMessage());
        }
        try {
            refundSettlementService.settleSuccess(refund, order);
        } catch (Exception e) {
            markRetry(refund);
            throw new BaseException("支付宝退款成功,写库失败"+e.getMessage());
        }
    }


    public CursorPageResult<UserRefundVO> userRefundPage(UserRefundPageQuery userRefundPageQuery) {
        Long userId=BaseContext.getCurrentId();
        Integer limit = userRefundPageQuery.getLimit() == null ? 10 : Math.min(userRefundPageQuery.getLimit(), 50);
        List<UserRefundVO> list=refundMapper.userPage(userId,userRefundPageQuery.getStatus(), limit + 1,userRefundPageQuery.getCursor());
        Boolean has=false;
        String  nextCursor=null;
        if(list.size()>limit){
            has=true;
            list=list.subList(0,limit);
            nextCursor=String.valueOf(list.get(limit-1).getId());
        }
        list = list.stream().peek(vo -> {
            vo.setStatusDesc(RefundStatus.of(vo.getStatus()).getDesc());
            if (vo.getPayAmount() != null && vo.getRefundAmount() != null) {
                vo.setFee(vo.getPayAmount().subtract(vo.getRefundAmount()));
            }
        }).toList();
        return new CursorPageResult<>(list,nextCursor,has);
    }

    private String generateRefundNo() {
        return "RE"+LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
    }

}
