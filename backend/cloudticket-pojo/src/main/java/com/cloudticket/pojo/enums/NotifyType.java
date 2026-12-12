package com.cloudticket.pojo.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 站内信类型（notify.type）
 */
@Getter
@AllArgsConstructor
public enum NotifyType {

    OPEN_SALE(1, "开售提醒"),
    ORDER(2, "订单"),
    REFUND(3, "退款"),
    SYSTEM(4, "系统");

    private final int code;
    private final String desc;

    public static NotifyType fromCode(Integer code) {
        if (code == null) {
            return SYSTEM;
        }
        for (NotifyType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        return SYSTEM;
    }
}
