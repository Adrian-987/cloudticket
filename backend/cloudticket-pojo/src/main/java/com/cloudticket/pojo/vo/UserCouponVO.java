package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 我的券包·券项
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserCouponVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户券 id（下单时传此值） */
    private Long userCouponId;

    /** 券模板 id */
    private Long couponId;

    /** 券名称 */
    private String name;

    /** 使用门槛（快照值） */
    private BigDecimal minAmount;

    /** 满减金额（快照值） */
    private BigDecimal reduceAmount;

    /** 状态：0 未使用 / 1 已使用 / 2 已过期 */
    private Integer status;

    /** 状态描述 */
    private String statusDesc;

    /** 过期时间（快照值） */
    private LocalDateTime expireTime;

    /** 领取时间 */
    private LocalDateTime getTime;
}
