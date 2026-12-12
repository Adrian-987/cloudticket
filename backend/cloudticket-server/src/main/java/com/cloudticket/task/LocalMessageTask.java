package com.cloudticket.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cloudticket.pojo.entity.LocalMessage;
import com.cloudticket.service.LocalMessageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadPoolExecutor;

@Component
@Slf4j
public class LocalMessageTask {

    @Autowired
    LocalMessageService localMessageService;

    @Autowired
    @Qualifier("mqSendExecutor")
    ThreadPoolExecutor mqSendExecutor;

    @Scheduled(fixedDelay = 60_000)
    public void resendUnsent() {
        List<LocalMessage> list = localMessageService.list(
                new LambdaQueryWrapper<LocalMessage>()
                        .eq(LocalMessage::getStatus, 0)                          // ① 未发送
                        .le(LocalMessage::getNextRetryTime, LocalDateTime.now()) // ② 到了重试时间
                        .lt(LocalMessage::getRetryCount, 5)                      // ③ 未超上限（5 次）
                        .last("LIMIT 100"));                                     // ④ 每批最多 100 条
        list.forEach(m -> mqSendExecutor.execute(() -> localMessageService.doSend(m)));      // 丢线程池发
    }
}
