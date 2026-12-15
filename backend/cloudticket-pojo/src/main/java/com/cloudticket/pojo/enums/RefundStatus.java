package com.cloudticket.pojo.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 退票状态（refund.status）
 */
@Getter
@AllArgsConstructor
public enum RefundStatus {

    WAIT_AUDIT(0, "待审核"),
    REFUNDING(1, "退款中"),
    REFUNDED(2, "已退款"),
    REJECTED(3, "已拒绝"),
    REFUND_FAILED(4, "退款失败");

    private final int code;
    private final String desc;

    public static RefundStatus fromCode(Integer code) {
        if (code == null) {
            return WAIT_AUDIT;
        }
        for (RefundStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return WAIT_AUDIT;
    }
}
