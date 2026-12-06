package com.cloudticket.task.test;

import com.cloudticket.pojo.dto.OrderCreateItemMessage;
import com.cloudticket.pojo.dto.OrderCreateMessage;
import com.cloudticket.rocketmq.MqProducer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 并发重复消息测试（仅当 ck.mq.concurrent=true 时执行）
 * 连发 10 条【同 orderNo、DB 无订单】的 CREATE 消息 → 验证并发撞唯一索引时基类能 catch DuplicateKeyException 视为成功
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "ck.mq.concurrent", havingValue = "true")
public class MqConcurrentRunner implements CommandLineRunner {

    @Autowired
    private MqProducer mqProducer;

    @Override
    public void run(String... args) {
        String orderNo = "CONC_TEST_" + System.currentTimeMillis();
        log.info("[并发测试] orderNo={} 连发 10 条", orderNo);
        for (int i = 0; i < 10; i++) {
            OrderCreateMessage msg = OrderCreateMessage.builder()
                    .orderNo(orderNo)
                    .userId(9999L).merchantId(1L).showId(1001L).sessionId(2001L)
                    .memberQty(0).realQty(1)
                    .amount(new BigDecimal("380.00")).payAmount(new BigDecimal("380.00"))
                    .expireTime(LocalDateTime.now().plusMinutes(15))
                    .items(List.of(OrderCreateItemMessage.builder()
                            .categoryId(3005L).attendeeIds(List.of(74L)).memberQty(0).realQty(1).build()))
                    .build();
            try {
                mqProducer.sendSync("cloudticket-order:CREATE", msg, orderNo);
            } catch (Exception e) {
                log.error("[并发测试] 第{}条发送失败", i + 1, e);
            }
        }
    }
}
