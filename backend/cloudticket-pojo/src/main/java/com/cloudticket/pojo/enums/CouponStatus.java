package com.cloudticket.pojo.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

// CouponStatus：0 停用 / 1 启用
@Getter
@AllArgsConstructor
public enum CouponStatus {
    DISABLED(0, "停用"),
    ENABLED(1, "启用");
    private final int code;
    private final String desc;
    public static CouponStatus of(Integer code) {
        if (code == null) {
            return null;
        }
        for (CouponStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return null;
    }
}