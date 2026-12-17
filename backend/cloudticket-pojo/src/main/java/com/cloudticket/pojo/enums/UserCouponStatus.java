package com.cloudticket.pojo.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

// UserCouponStatus：0 未使用 / 1 已使用 / 2 已过期
@Getter
@AllArgsConstructor
public enum UserCouponStatus {
    UNUSED(0, "未使用"),
    USED(1, "已使用"),
    EXPIRED(2, "已过期");
    private final int code;
    private final String desc;


    public static UserCouponStatus of(String planCode) {
        if (planCode== null) {
            return null;
        }
        for (UserCouponStatus status: values()) {
            if (Objects.equals(status.name(), planCode)) {
                return status;
            }
        }
        return null;
    }
}