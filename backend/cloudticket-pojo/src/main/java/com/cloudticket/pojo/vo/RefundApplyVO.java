package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 申请退票返回
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefundApplyVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 退款单号 */
    private String refundNo;

    /** 订单实付金额 */
    private BigDecimal payAmount;

    /** 手续费（会员为 0） */
    private BigDecimal fee;

    /** 预计到账金额 */
    private BigDecimal refundAmount;

    /** 状态：0 待审核 */
    private Integer status;

    /** 状态描述 */
    private String statusDesc;
}
