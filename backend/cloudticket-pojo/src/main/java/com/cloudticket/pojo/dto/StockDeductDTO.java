package com.cloudticket.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 库存扣减入参（P3 秒杀：Lua 双池扣减）
 * <p>
 * 调用方：下单接口（扣减成功后才发 MQ）。
 * 约束：qty 必须等于 idCards 数量（实名一人一票）。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StockDeductDTO {

    /** 场次 id */
    private Long sessionId;

    /** 票档 id */
    private Long categoryId;

    /** 票数（= 证件数） */
    private Integer qty;

    /** 用户 id */
    private Long userId;

    /** 是否会员（会员先扣会员池，不足转公开池） */
    private Boolean vip;

    /** 该票档限购数 */
    private Integer limitPerUser;

    /** 观演人证件号列表 */
    private List<String> idCards;

    /** 订单号（流水 key + MQ 幂等键） */
    private String orderNo;

    /** 场次停售时间 */
    private LocalDateTime saleEndTime;
}
