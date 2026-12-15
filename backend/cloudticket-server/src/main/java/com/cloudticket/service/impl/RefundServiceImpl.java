package com.cloudticket.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cloudticket.common.context.BaseContext;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.mapper.RefundMapper;
import com.cloudticket.mapper.SessionMapper;
import com.cloudticket.mapper.TicketMapper;
import com.cloudticket.mapper.UserMapper;
import com.cloudticket.pojo.dto.RefundCreateDTO;
import com.cloudticket.pojo.entity.*;
import com.cloudticket.pojo.enums.OrderStatus;
import com.cloudticket.pojo.enums.RefundStatus;
import com.cloudticket.pojo.enums.TicketStatus;
import com.cloudticket.pojo.vo.RefundApplyVO;
import com.cloudticket.service.OrderService;
import com.cloudticket.service.RefundService;
import com.cloudticket.strategy.RefundFeeStrategy;
import com.cloudticket.strategy.RefundFeeStrategyFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class RefundServiceImpl extends ServiceImpl<RefundMapper, Refund>  implements RefundService {

    @Autowired
    OrderService orderService;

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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RefundApplyVO apply(RefundCreateDTO dto) {
        Long userId= BaseContext.getCurrentId();
        //1.校验订单存在和归属
        Orders order = orderService.getOne(Wrappers.lambdaQuery(Orders.class)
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
        if (session.getSessionTime().isBefore(LocalDateTime.now().plusHours(48))) {
            throw new BaseException("已过退票截止时间（开演前 48 小时）");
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

    private String generateRefundNo() {
        return "RE"+LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
    }
}
