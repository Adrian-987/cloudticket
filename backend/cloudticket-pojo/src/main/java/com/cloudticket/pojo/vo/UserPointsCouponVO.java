package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 积分券商店列表项（可兑换的积分券模板）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserPointsCouponVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 券模板 id */
    private Long couponId;

    /** 券名称 */
    private String name;

    /** 使用门槛（订单原价不低于该值） */
    private BigDecimal minAmount;

    /** 满减金额 */
    private BigDecimal reduceAmount;

    /** 有效期开始 */
    private LocalDateTime validStart;

    /** 有效期结束 */
    private LocalDateTime validEnd;

    /** 兑换所需积分（> 0） */
    private Integer pointsCost;

    /** 剩余可兑数量（total - issued，可为 0） */
    private Integer remainCount;

    /** 当前用户是否已兑换过该券（true 时前端置灰） */
    private Boolean exchanged;
}
