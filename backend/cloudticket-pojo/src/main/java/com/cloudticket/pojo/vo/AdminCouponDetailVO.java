package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 管理端优惠券编辑回显。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminCouponDetailVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String name;
    private BigDecimal minAmount;
    private BigDecimal reduceAmount;
    private LocalDateTime validStart;
    private LocalDateTime validEnd;
    private Integer total;
    /** 已领取数量，仅供展示 */
    private Integer issued;
    private Integer pointsCost;
}
