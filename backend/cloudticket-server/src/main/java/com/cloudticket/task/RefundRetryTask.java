package com.cloudticket.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.mapper.OrderMapper;
import com.cloudticket.mapper.RefundMapper;
import com.cloudticket.pojo.entity.Orders;
import com.cloudticket.pojo.entity.Refund;
import com.cloudticket.pojo.enums.RefundStatus;
import com.cloudticket.service.PaymentService;
import com.cloudticket.service.RefundService;
import com.cloudticket.service.impl.RefundSettlementService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Slf4j
public class RefundRetryTask {

    @Autowired
    RefundMapper refundMapper;

    @Autowired
    OrderMapper orderMapper;


    @Autowired
    RefundService refundService;

    @Scheduled(fixedDelay = 60_000)
    public void retryFailed(){
        List<Refund> list = refundMapper.selectList(new LambdaQueryWrapper<Refund>()
                .eq(Refund::getStatus, RefundStatus.REFUNDING.getCode())    // 1 退款中
                .le(Refund::getNextRetryTime, LocalDateTime.now())          // 到重试时间
                .lt(Refund::getRetryCount, 10)                              // 未超上限
                .last("LIMIT 100"));
        for (Refund r:list){
            // ★ 抢占：把 next_retry_time 推后 2 分钟（多实例/万一重叠，只有抢到的处理）
            int grabbed = refundMapper.update(new LambdaUpdateWrapper<Refund>()
                    .eq(Refund::getId, r.getId())
                    .eq(Refund::getStatus, 1)
                    .le(Refund::getNextRetryTime, LocalDateTime.now())
                    .set(Refund::getNextRetryTime, LocalDateTime.now().plusMinutes(1)));
            if(grabbed==0){
                continue;
            }
            Orders orders=orderMapper.selectById(r.getOrderId());
            if (orders == null) {
                log.error("重试找不到订单 refundNo={}", r.getRefundNo());
                continue;
            }
            try {
                refundService.doRefund(orders,r);
            } catch (Exception e) {
                log.error("该退款订单执行失败,orderNo={}",orders.getOrderNo(),e);
            }
        }
    }
}
