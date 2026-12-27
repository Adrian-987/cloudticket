package com.cloudticket.pojo.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 管理端·创建优惠券（满减券）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminCouponCreateDTO {

    /** 券名称，1~64 字 */
    @NotBlank(message = "券名称不能为空")
    @Size(max = 64, message = "券名称最长 64 字")
    private String name;

    /** 使用门槛 ≥ 0 */
    @NotNull(message = "使用门槛不能为空")
    @DecimalMin(value = "0", message = "使用门槛不能小于 0")
    private BigDecimal minAmount;

    /** 满减金额 > 0 且 ≤ minAmount（后者在 service 里校验） */
    @NotNull(message = "满减金额不能为空")
    @DecimalMin(value = "0", inclusive = false, message = "满减金额必须大于 0")
    private BigDecimal reduceAmount;

    @NotNull(message = "有效期开始不能为空")
    private LocalDateTime validStart;

    /** 须晚于 validStart（service 里校验） */
    @NotNull(message = "有效期结束不能为空")
    private LocalDateTime validEnd;

    /** 发行总量，必须 > 0 */
    @NotNull(message = "发行总量不能为空")
    @Min(value = 1, message = "发行总量必须大于 0")
    private Integer total;

    /** 积分兑换价：不传 = 普通领取券（落库 0）；> 0 = 仅积分兑换券（所需积分）；须 ≥ 0 */
    @Min(value = 0, message = "兑换所需积分不能小于 0")
    private Integer pointsCost;
}
