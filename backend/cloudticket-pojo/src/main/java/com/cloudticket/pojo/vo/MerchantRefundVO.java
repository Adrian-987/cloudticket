package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 主办方端退票申请列表项
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerchantRefundVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String refundNo;

    private String orderNo;

    /** 演出名称 */
    private String showTitle;

    /** 场次开演时间 */
    private LocalDateTime sessionTime;

    /** 申请人手机号（脱敏） */
    private String userPhone;

    /** 是否会员：0 否 / 1 是 */
    private Integer isVip;

    /** 退票张数 */
    private Integer ticketCount;

    /** 订单实付金额 */
    private BigDecimal payAmount;

    /** 手续费 */
    private BigDecimal fee;

    /** 实退金额 */
    private BigDecimal refundAmount;

    /** 状态 */
    private Integer status;

    /** 状态描述 */
    private String statusDesc;

    /** 申请原因 */
    private String reason;

    /** 申请时间 */
    private LocalDateTime createTime;
}
