package com.cloudticket.pojo.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 本地消息表（local_message）—— 发件箱模式
 *
 * <p>用途：业务事务内写入"待发送消息"，事务提交后异步发送；
 * 发送失败的记录由定时任务重发，避免消息丢失。</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("local_message")
public class LocalMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 业务号（唯一，防重复记录，如 orderNo:PAY_SUCCESS） */
    private String bizNo;

    /** MQ 目标（topic:tag，如 cloudticket-order:PAY_SUCCESS） */
    private String topicTag;

    /** 消息内容（JSON） */
    private String payload;

    /** 状态：0 待发送 / 1 已发送 / 2 发送失败 */
    private Integer status;

    /** 重试次数 */
    private Integer retryCount;

    /** 下次重试时间 */
    private LocalDateTime nextRetryTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT)
    private Long createUser;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateUser;
}
