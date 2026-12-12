package com.cloudticket.service.impl;


import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cloudticket.mapper.LocalMessageMapper;
import com.cloudticket.pojo.entity.LocalMessage;
import com.cloudticket.rocketmq.MqProducer;
import com.cloudticket.service.LocalMessageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.concurrent.ThreadPoolExecutor;

@Slf4j
@Service
public class LocalMessageServiceImpl  extends ServiceImpl<LocalMessageMapper, LocalMessage>implements LocalMessageService {

    @Autowired
    LocalMessageMapper localMessageMapper;

    @Autowired
    @Qualifier("mqSendExecutor")
    ThreadPoolExecutor threadPoolExecutor;

    @Autowired
    MqProducer mqProducer;

    public void sendMessage(String bizNo,String topiTag,Object payload){
        LocalMessage message = LocalMessage.builder()
                .bizNo(bizNo)
                .topicTag(topiTag)
                .payload(JSON.toJSONString(payload))
                .status(0)
                .retryCount(0)
                .nextRetryTime(LocalDateTime.now().plusMinutes(1))
                .build();
        localMessageMapper.insert(message);
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            log.warn("sendMessage 未在事务内调用 bizNo={}，将由定时任务兜底重发", bizNo);
        }
        //检查是否在事务中,如果事务结束会执行的行为,自定义线程池发送同步mq消息
        if (TransactionSynchronizationManager.isSynchronizationActive()){
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    threadPoolExecutor.execute(()->{
                        doSend(message);
                    });
                }
            });
        }
    }

    public void doSend(LocalMessage message) {
        try {
            mqProducer.sendSync(message.getTopicTag(),message.getPayload(),message.getBizNo());
            lambdaUpdate().eq(LocalMessage::getId,message.getId())
                    .set(LocalMessage::getStatus,1)
                    .update();
        }catch (Exception e){
            log.warn("本地消息发送失败 bizNo={}，等待重试", message.getBizNo(), e);
            // ③ 失败：重试次数 +1，下次重试时间推后 1 分钟；status 保持 0
            lambdaUpdate().eq(LocalMessage::getId, message.getId())
                    .set(LocalMessage::getRetryCount, message.getRetryCount() + 1)
                    .set(LocalMessage::getNextRetryTime, LocalDateTime.now().plusMinutes(1))
                    .update();
        }
    }
}
