package com.cloudticket.rocketmq;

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
        }catch (Exception e){
            if (message.getReconsumeTimes()<RECONSUMETIME){
                throw new RuntimeException(e);
            }
            mqFailureRecordService.record(message,e);
        }
    }
}
