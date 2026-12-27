package com.cloudticket.pojo.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 管理端·编辑/启停优惠券（字段都可空，传了才改）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminCouponUpdateDTO {

    @Size(max = 64, message = "券名称最长 64 字")
    private String name;

    @DecimalMin(value = "0", message = "使用门槛不能小于 0")
    private BigDecimal minAmount;

    @DecimalMin(value = "0", inclusive = false, message = "满减金额必须大于 0")
    private BigDecimal reduceAmount;

    private LocalDateTime validStart;

    private LocalDateTime validEnd;

    /** 发行总量：须 ≥ 当前 issued（且 > 0），只增不减 */
    @Min(value = 1, message = "发行总量必须大于 0")
    private Integer total;

    /** 积分兑换价：0 普通领取券 / > 0 仅积分兑换券；传了须 ≥ 0，不传不改 */
    @Min(value = 0, message = "兑换所需积分不能小于 0")
    private Integer pointsCost;

}
