package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户端退票记录列表项
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserRefundVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String refundNo;

    private String orderNo;

    /** 演出名称 */
    private String showTitle;

    /** 场次开演时间 */
    private LocalDateTime sessionTime;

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

    /** 审核备注（拒绝理由） */
    private String auditRemark;

    /** 申请时间 */
    private LocalDateTime createTime;
}
