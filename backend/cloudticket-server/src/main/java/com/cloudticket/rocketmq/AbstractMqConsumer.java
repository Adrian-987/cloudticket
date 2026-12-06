package com.cloudticket.rocketmq;

import com.cloudticket.common.exception.MqBizException;
import com.cloudticket.service.MqFailureRecordService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public abstract class AbstractMqConsumer implements RocketMQListener<MessageExt> {

    private static final int RECONSUMETIME=3;

    @Autowired
    MqFailureRecordService mqFailureRecordService;

    protected abstract void handle(MessageExt msg) throws Exception;


    @Override
    public void onMessage(MessageExt message) {
        try {
            handle(message);
        } catch (MqBizException e) {
            // 业务永久失败（重试无意义）：直接落失败表 + ACK，不重试
            mqFailureRecordService.record(message, e);
            log.warn("MQ业务异常，直接落表不重试 topic={} key={} msg={}",
                    message.getTopic(), message.getKeys(), e.getMessage());
        } catch (Exception e) {
            // 临时异常（DB 超时/死锁等）：重试 3 次，仍失败则落表 + ACK
            if (message.getReconsumeTimes() < RECONSUMETIME) {
                throw new RuntimeException(e);
            }
            mqFailureRecordService.record(message, e);
        }
    }
}
