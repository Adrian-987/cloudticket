package com.cloudticket.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 站内信（notify）
 *
 * <p>用于开售提醒、订单结果、退款结果、系统通知等；由业务侧统一经 NotifyService.send 写入。
 * 注意：该表仅有 create_time，无审计四字段。</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("notify")
public class Notify implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 接收用户 id */
    private Long userId;

    /** 类型：1 开售提醒 / 2 订单 / 3 退款 / 4 系统 */
    private Integer type;

    /** 标题 */
    private String title;

    /** 内容 */
    private String content;

    /** 关联业务号（订单号/退款单号，用于跳转） */
    private String bizNo;

    /** 是否已读：0 未读 1 已读 */
    private Integer isRead;

    /** 创建时间（数据库默认 CURRENT_TIMESTAMP） */
    private LocalDateTime createTime;
}
