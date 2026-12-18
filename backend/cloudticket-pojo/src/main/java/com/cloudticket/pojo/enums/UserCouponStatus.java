package com.cloudticket.pojo.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

// UserCouponStatus：0 未使用 / 1 已使用 / 2 已过期（前端约定；DB 只存 0/1，2 由 status=0 且 expire_time<=now 查询派生，不落库、无定时任务）
@Getter
@AllArgsConstructor
public enum UserCouponStatus {
    UNUSED(0, "未使用"),
    USED(1, "已使用"),
    EXPIRED(2, "已过期");
    private final int code;
    private final String desc;


    public static UserCouponStatus of(Integer code) {
        if (code == null) {
            return UNUSED;
        }
        for (UserCouponStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return UNUSED;
    }
}
