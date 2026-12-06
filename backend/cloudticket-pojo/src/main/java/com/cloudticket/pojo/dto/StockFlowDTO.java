package com.cloudticket.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 扣减流水（Redis order:stock:{orderNo}:{categoryId} 的读取结果）
 * <p>
 * 由 Lua 扣减时写入；orderCreate 组 MQ 消息（拿 memberQty/realQty）、
 * rollback 回补（知道扣了多少、从哪个池扣）都靠它。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StockFlowDTO {

    private Long sessionId;

    private Long categoryId;

    /** 扣减票数 */
    private Integer qty;

    /** 会员池扣减数 */
    private Integer memberQty;

    /** 公开池扣减数 */
    private Integer realQty;

    /** 用户 id */
    private Long userId;

    /** DEDUCTED（已扣）/ ORDERED（已落库）/ RELEASED（已释放） */
    private String status;

    /** 证件号（逗号分隔；对账回补时释放证件用） */
    private String idCards;
}
