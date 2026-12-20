package com.cloudticket.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data @Builder
@AllArgsConstructor
@NoArgsConstructor
public class OrderCreateMessage {
    private String orderNo;
    private Long userId;
    private Long merchantId;          // ← 补：orders.merchant_id
    private Long showId;
    private Long sessionId;
    private Integer memberQty;        // ← 补（关键）：从会员池扣了几张
    private Integer realQty;          // ← 补（关键）：从公开池扣了几张
    private BigDecimal amount;
    private BigDecimal payAmount;
    private LocalDateTime expireTime;   // ← 同步段算好，消费者直接落库（重试不漂移）
    private List<OrderCreateItemMessage> items;
    private Long couponId;
    private Long userCouponId;
    private BigDecimal reduceAmount;
}
