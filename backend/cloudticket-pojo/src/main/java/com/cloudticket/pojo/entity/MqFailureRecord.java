package com.cloudticket.pojo.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("mq_failure_record")
public class MqFailureRecord implements Serializable {
    @TableId(type = IdType.AUTO) private Long id;
    private String topic;        // 哪个主题的消息失败了
    private String msgKey;       // 业务标识（orderNo）→ 能定位到哪笔业务
    private String msgBody;      // 消息原文（JSON）→ 以后能"重放"
    private String errorMsg;     // 失败原因（异常摘要）
    private Integer retryTimes;  // 重试了几次
    private Integer status;      // 0待处理 1已补偿 2已忽略（P4 对账用）
    // 审计四字段（AutoFill 自动填）
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT)
    private Long createUser;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateUser;

}
