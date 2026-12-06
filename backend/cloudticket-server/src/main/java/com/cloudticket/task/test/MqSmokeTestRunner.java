package com.cloudticket.task.test;

import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.apache.rocketmq.spring.support.RocketMQHeaders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

/**
 * MQ 冒烟测试（仅当 ck.mq.smoke=true 时执行）
 * 用法：启动参数加 -Dck.mq.smoke=true，确认能发消息后即可删除本类
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "ck.mq.smoke", havingValue = "true")
public class MqSmokeTestRunner implements CommandLineRunner {

    @Autowired(required = false)
    private RocketMQTemplate rocketMQTemplate;

    @Override
    public void run(String... args) {
        if (rocketMQTemplate == null) {
            log.warn("MQ冒烟测试：RocketMQTemplate 未注入（starter 未生效）");
            return;
        }
        try {
            SendResult r = rocketMQTemplate.syncSend(
                    "cloudticket-order:CREATE",
                    MessageBuilder.withPayload("{\"orderNo\":\"SMOKE001\",\"qty\":2}")
                            .setHeader(RocketMQHeaders.KEYS, "SMOKE001")
                            .build());
            log.info("MQ冒烟测试成功 status={} msgId={}",
                    r.getSendStatus(), r.getMsgId());
        } catch (Exception e) {
            log.error("MQ冒烟测试失败", e);
        }
    }
}
