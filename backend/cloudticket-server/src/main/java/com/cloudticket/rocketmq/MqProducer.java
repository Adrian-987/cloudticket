package com.cloudticket.rocketmq;

import com.cloudticket.common.exception.BaseException;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.client.producer.SendStatus;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.apache.rocketmq.spring.support.RocketMQHeaders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class MqProducer {
    @Autowired
    private RocketMQTemplate rocketMQTemplate;

    /** 同步发送：SEND_OK 才算成功，否则抛异常（调用方回补库存） */
    public void sendSync(String topicTag, Object payload, String key) {
        Message<Object> msg = MessageBuilder.withPayload(payload)
                .setHeader(RocketMQHeaders.KEYS, key).build();
        SendResult r = rocketMQTemplate.syncSend(topicTag, msg);
        if (r.getSendStatus() != SendStatus.SEND_OK) {
            throw new BaseException("消息发送失败：" + r.getSendStatus());
        }
        log.info("MQ发送成功 topic={} key={} msgId={}", topicTag, key, r.getMsgId());
    }

    /** 延时消息（超时取消用） */
    public void sendDelay(String topicTag, Object payload, String key, int delaySeconds) {
        Message<Object> msg = MessageBuilder.withPayload(payload)
                .setHeader(RocketMQHeaders.KEYS, key).build();
        SendResult r = rocketMQTemplate.syncSendDelayTimeSeconds(topicTag, msg, delaySeconds);
        if (r.getSendStatus() != SendStatus.SEND_OK) {
            throw new BaseException("延时消息发送失败：" + r.getSendStatus());
        }
        log.info("MQ延时消息发送成功 topic={} key={} delay={}s msgId={}",
                topicTag, key, delaySeconds, r.getMsgId());
    }
}
