package com.cloudticket.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 申请退票入参
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RefundCreateDTO {

    /** 订单号 */
    @NotBlank(message = "订单号不能为空")
    private String orderNo;

    /** 退票原因 */
    @Size(max = 200, message = "退票原因最长 200 字")
    private String reason;
}
