package com.cloudticket.pojo.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 积分流水类型（points_log.type）
 */
@Getter
@AllArgsConstructor
public enum PointsLogType {

    SIGN(1, "签到奖励"),
    EXCHANGE(2, "积分兑换");

    private final int code;
    private final String desc;

    /**
     * 按数据库存储的数字反查枚举，未匹配返回 null
     */
    public static PointsLogType of(Integer code) {
        if (code == null) {
            return null;
        }
        for (PointsLogType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        return null;
    }
}
