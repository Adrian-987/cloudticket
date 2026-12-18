package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 领取中心列表项（可领取的券 + 当前用户是否已领）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserCouponListItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 券模板 id */
    private Long couponId;

    /** 券名称（如：满 200 减 30） */
    private String name;

    /** 使用门槛（订单原价不低于该值） */
    private BigDecimal minAmount;

    /** 满减金额 */
    private BigDecimal reduceAmount;

    /** 有效期开始 */
    private LocalDateTime validStart;

    /** 有效期结束 */
    private LocalDateTime validEnd;

    /** 剩余可领数量（总量 - 已领） */
    private Integer remainCount;

    /** 当前用户是否已领取（true 时前端置灰按钮） */
    private Boolean received;
}
