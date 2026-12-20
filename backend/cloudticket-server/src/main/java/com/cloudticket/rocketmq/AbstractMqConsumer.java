package com.cloudticket.rocketmq;

import com.cloudticket.common.exception.MqBizException;
import com.cloudticket.service.MqFailureRecordService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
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
            mqFailureRecordService.record(message, e);          // 业务失败：落表、不重试
        } catch (DuplicateKeyException e) {                      // ← 新增这一支
            log.warn("唯一索引冲突（幂等命中，视为成功）topic={} key={}",
                    message.getTopic(), message.getKeys());
            // 正常返回 → ACK：不重试、不落表
        } catch (Exception e) {                                 //未知异常,重试3次,3次以上,落库并结束重试
            if (message.getReconsumeTimes() < RECONSUMETIME) throw new RuntimeException(e);
            mqFailureRecordService.record(message, e);
        }
    }
}
