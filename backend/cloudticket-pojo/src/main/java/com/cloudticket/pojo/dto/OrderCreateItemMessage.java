package com.cloudticket.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OrderCreateItemMessage {
    private Long categoryId;
    private List<Long> attendeeIds;   // ← 补上：消费者查 DB 补姓名/证件
    private Integer memberQty;        // 该票档会员池扣几张
    private Integer realQty;          // 该票档公开池扣几张
    // qty 不用单独存，= attendeeIds.size()
}