package com.cloudticket.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cloudticket.pojo.entity.MqFailureRecord;
import org.apache.rocketmq.common.message.MessageExt;

public interface MqFailureRecordService extends IService<MqFailureRecord> {
    /** 记录一次消费失败（落表 + 告警） */
    void record(MessageExt msg, Exception e);
}
