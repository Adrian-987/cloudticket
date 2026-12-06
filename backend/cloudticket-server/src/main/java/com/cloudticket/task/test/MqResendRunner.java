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
 * 重复消息幂等测试（仅当 ck.mq.resend=true 时执行）
 * 发送一条与已落库订单【同 orderNo】的 CREATE 消息 → 消费者应"幂等命中"直接 ACK，不重复插单
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "ck.mq.resend", havingValue = "true")
public class MqResendRunner implements CommandLineRunner {

    @Autowired
    private MqProducer mqProducer;

    @Override
    public void run(String... args) {
        OrderCreateMessage msg = OrderCreateMessage.builder()
                .orderNo("20261206004832692250")
                .userId(20L).merchantId(1L).showId(1001L).sessionId(2001L)
                .memberQty(0).realQty(1)
                .amount(new BigDecimal("380.00")).payAmount(new BigDecimal("380.00"))
                .expireTime(LocalDateTime.now().plusMinutes(15))
                .items(List.of(OrderCreateItemMessage.builder()
                        .categoryId(3005L).attendeeIds(List.of(74L)).memberQty(0).realQty(1).build()))
                .build();
        try {
            mqProducer.sendSync("cloudticket-order:CREATE", msg, msg.getOrderNo());
            log.info("[重发测试] 已发送重复消息 orderNo={}", msg.getOrderNo());
        } catch (Exception e) {
            log.error("[重发测试] 发送失败", e);
        }
    }
}
