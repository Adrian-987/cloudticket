package com.cloudticket.task;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudticket.pojo.entity.Orders;
import com.cloudticket.pojo.enums.OrderStatus;
import com.cloudticket.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;


@Component
@Slf4j
public class TimeoutOrdersTask {

    @Autowired
    OrderService orderService;

    @Scheduled(fixedDelay = 60_000)
    public void TimeoutOrders(){
        List<Orders> list = orderService.list(Wrappers.lambdaQuery(Orders.class)
                .eq(Orders::getStatus, OrderStatus.WAIT_PAY.getCode())
                .lt(Orders::getExpireTime, LocalDateTime.now().minusSeconds(10)));
        list.forEach(orders -> {
            try {
                orderService.cancelTimeout(orders.getOrderNo());
            } catch (Exception e) {
                log.error("超时取消失败 orderNo={}", orders.getOrderNo(), e);   // 单个失败不影响其他
            }
        });
    }
}
