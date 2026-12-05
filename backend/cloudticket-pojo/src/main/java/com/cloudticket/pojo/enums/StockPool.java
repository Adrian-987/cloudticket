package com.cloudticket.pojo.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 库存池来源（ticket.pool / order_item.pool），P3 双池
 * 1 公开池（所有人可买）/ 2 会员池（会员专享，会员不足自动转公开池）
 */
@Getter
@AllArgsConstructor
public enum StockPool {

    PUBLIC(1, "公开池"),
    MEMBER(2, "会员池");

    private final int code;
    private final String desc;

    /** 按数据库存储的数字反查枚举，未匹配返回 null */
    public static StockPool of(Integer code) {
        if (code == null) {
            return null;
        }
        for (StockPool pool : values()) {
            if (pool.code == code) {
                return pool;
            }
        }
        return null;
    }
}
