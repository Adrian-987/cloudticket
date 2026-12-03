package com.cloudticket.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cloudticket.mapper.MqFailureRecordMapper;
import com.cloudticket.pojo.entity.MqFailureRecord;
import com.cloudticket.service.MqFailureRecordService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.common.message.MessageExt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
@Slf4j
public class MqFailureRecordServiceImpl extends ServiceImpl<MqFailureRecordMapper, MqFailureRecord>implements MqFailureRecordService {

    @Autowired
    MqFailureRecordMapper mqFailureRecordMapper;

    @Override
    public void record(MessageExt msg, Exception e) {
        try {
            MqFailureRecord r = MqFailureRecord.builder()
                    .topic(msg.getTopic())
                    .msgKey(msg.getKeys())
                    .msgBody(new String(msg.getBody(), StandardCharsets.UTF_8))
                    .errorMsg(StrUtil.maxLength(e.getMessage(), 500))   // 截断，防超字段长度
                    .retryTimes(msg.getReconsumeTimes())
                    .status(0)
                    .build();
            mqFailureRecordMapper.insert(r);
        } catch (Exception ex) {
            // 落表失败也不能让消费再抛异常（否则无限重试）
            log.error("失败记录写入异常", ex);
        }
        log.error("MQ消费失败已记录 topic={} key={} retry={}", msg.getTopic(), msg.getKeys(), msg.getReconsumeTimes(), e);
    }
}
