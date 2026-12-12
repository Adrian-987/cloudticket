package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 站内信列表项（用户端消息中心）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotifyVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    /** 类型：1 开售提醒 / 2 订单 / 3 退款 / 4 系统 */
    private Integer type;

    /** 类型描述 */
    private String typeDesc;

    private String title;

    private String content;

    /** 关联业务号（订单号/退款单号，前端用于跳转） */
    private String bizNo;

    /** 0 未读 1 已读 */
    private Integer isRead;

    private LocalDateTime createTime;
}
