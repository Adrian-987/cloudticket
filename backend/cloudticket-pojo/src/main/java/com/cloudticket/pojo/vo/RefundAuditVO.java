package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 审核退票返回
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefundAuditVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 退款单号 */
    private String refundNo;

    /** 状态：1 退款中 / 2 已退款 / 3 已拒绝 */
    private Integer status;

    /** 状态描述 */
    private String statusDesc;
}
