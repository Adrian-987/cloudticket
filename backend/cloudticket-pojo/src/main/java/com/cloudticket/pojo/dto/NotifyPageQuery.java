package com.cloudticket.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 站内信列表查询参数（用户端，游标分页）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class NotifyPageQuery {

    /** 类型筛选：1 开售提醒 / 2 订单 / 3 退款 / 4 系统（不传为全部） */
    private Integer type;

    /** 已读筛选：0 未读 / 1 已读（不传为全部） */
    private Integer isRead;

    /** 游标：上一页最后一条消息 id（首页不传） */
    private Long cursor;

    /** 每页条数（默认 10，上限 50） */
    private Integer limit = 10;
}
