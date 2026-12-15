package com.cloudticket.pojo.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MerchantAuditDTO {
    @NotNull(message = "审核结果不能为空")
    private Boolean approved;
    private String remark;
}
