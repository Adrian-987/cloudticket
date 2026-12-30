package com.cloudticket.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.mapper.*;
import com.cloudticket.pojo.dto.StockDeductDTO;
import com.cloudticket.pojo.entity.Notify;
import com.cloudticket.pojo.entity.Orders;
import com.cloudticket.pojo.entity.Refund;
import com.cloudticket.pojo.entity.Ticket;
import com.cloudticket.pojo.enums.NotifyType;
import com.cloudticket.pojo.enums.OrderStatus;
import com.cloudticket.pojo.enums.RefundStatus;
import com.cloudticket.pojo.enums.TicketStatus;
import com.cloudticket.pojo.vo.CategoryCountVO;
import com.cloudticket.service.NotifyService;
import com.cloudticket.service.OrderService;
import com.cloudticket.service.StockService;
import lombok.extern.slf4j.Slf4j;
import org.checkerframework.checker.units.qual.A;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Slf4j
public class RefundSettlementService {

    @Autowired
    OrderMapper orderMapper;

    @Autowired
    RefundMapper refundMapper;

    @Autowired
    TicketMapper ticketMapper;

    @Autowired
    NotifyService notifyService;

    @Autowired
    StockService stockService;

    @Autowired
    StockMapper stockMapper;

    @Autowired
    OrderItemMapper orderItemMapper;
    @Autowired
    private UserCouponMapper userCouponMapper;

    @Transactional(rollbackFor = Exception.class)
    public void settleSuccess(Refund refund, Orders order) {
        // ① 订单 CAS：6(退款中) → 7(已退款)
        int o = orderMapper.update( new LambdaUpdateWrapper<Orders>()
                .eq(Orders::getId, order.getId())
                .eq(Orders::getStatus, OrderStatus.REFUNDING.getCode())
                .set(Orders::getStatus, OrderStatus.REFUNDED.getCode()));
        if (o == 0){
            throw new BaseException("订单状态已变化");
        }
        // ② 退票单：1(退款中) → 2(已退款)
        refundMapper.update(new LambdaUpdateWrapper<Refund>()
                .eq(Refund::getId, refund.getId())
                .eq(Refund::getStatus, RefundStatus.REFUNDING.getCode())
                .set(Refund::getStatus, RefundStatus.REFUNDED.getCode()));

        // ③ 票：全置"已退款(3)"
        ticketMapper.update( new LambdaUpdateWrapper<Ticket>()
                .eq(Ticket::getOrderId, order.getId())
                .set(Ticket::getStatus, TicketStatus.REFUNDED.getCode()));

        // ④ DB 库存回减：session_category_stock 按 orders.pool_type + member_qty/real_qty
        Long sessionId = order.getSessionId();
        List<CategoryCountVO> list=orderItemMapper.selectCount1(order.getId());
        if (list==null){
            throw new BaseException("订单明细不存在");
        }
        Set<Long> categoryIds=new HashSet<>();
        for (CategoryCountVO categoryCountVO:list){
            // 按票来源池回补：1公开池 → cancelCount；2会员池 → cancelMemberCount
            int row=0;
            if (categoryCountVO.getPool() == 2){
                row=stockMapper.cancelMemberCount(sessionId, categoryCountVO.getCategoryId(), categoryCountVO.getCnt());
            }else {
                row=stockMapper.cancelCount(sessionId, categoryCountVO.getCategoryId(), categoryCountVO.getCnt());
            }
            if (row == 0) {
                log.warn("库存回补失败 orderNo={} sessionId={} categoryId={} pool={} cnt={}",
                        order.getOrderNo(), sessionId, categoryCountVO.getCategoryId(),
                        categoryCountVO.getPool(), categoryCountVO.getCnt());
                throw new BaseException("库存回补失败");
            }
            if (categoryIds.add(categoryCountVO.getCategoryId())){
                List<String> cards = orderItemMapper.selectIdCards(order.getId(), categoryCountVO.getCategoryId());  // 新增 SQL
                stockService.rollback(StockDeductDTO.builder()
                        .orderNo(order.getOrderNo())
                        .categoryId(categoryCountVO.getCategoryId())
                        .sessionId(order.getSessionId())
                        .userId(order.getUserId()).idCards(cards)
                        .build());
            }

        }

        // ⑦ 退券：释放本单核销的优惠券（status 1→0，清空 order_id/use_time）
        userCouponMapper.release(order.getId(), order.getUserId());
        // ⑧ 站内信（type=3 退款）
        notifyService.save(Notify.builder()
                .userId(order.getUserId()).type(NotifyType.REFUND.getCode())
                .title("退款已到账").content("订单 " + order.getOrderNo() + " 退款 ¥" + refund.getAmount() + " 已原路退回")
                .bizNo(refund.getRefundNo()).isRead(0).build());

    }
}
