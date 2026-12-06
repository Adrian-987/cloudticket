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
    String orderNo;
    Long userId;
    Long merchantId;          // ← 补：orders.merchant_id
    Long showId;
    Long sessionId;
    Integer memberQty;        // ← 补（关键）：从会员池扣了几张
    Integer realQty;          // ← 补（关键）：从公开池扣了几张
    BigDecimal amount;
    BigDecimal payAmount;
    LocalDateTime expireTime;   // ← 同步段算好，消费者直接落库（重试不漂移）
    List<OrderCreateItemMessage> items;
}
