package com.cloudticket.pojo.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PaySuccessMessage {
    private String orderNo;
    private Long userId;
    private Long merchantId;
    private Long showId;
    private String showTitle;    // ★ 建议加：消息自包含，消费者不用查库
    /** 下单用户手机号（已脱敏，如 138****5678，播报使用） */
    private String userPhone;
    private BigDecimal payAmount;
    private String payTime;
}