package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 管理端·券模板列表项
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminCouponPageVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String name;

    /** 使用门槛 */
    private BigDecimal minAmount;

    /** 满减金额 */
    private BigDecimal reduceAmount;

    private LocalDateTime validStart;

    private LocalDateTime validEnd;

    /** 发行总量 */
    private Integer total;

    /** 已领取数量 */
    private Integer issued;

    /** 积分兑换价：0 普通领取券 / > 0 仅积分兑换券（所需积分） */
    private Integer pointsCost;

    /** 已使用数量（user_coupon.status=1） */
    private Integer usedCount;

    /** 0 停用 / 1 启用 */
    private Integer status;

    private String statusDesc;
}
