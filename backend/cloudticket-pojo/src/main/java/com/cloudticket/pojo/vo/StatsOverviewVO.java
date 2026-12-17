package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 数据面板·概览卡片（演出级聚合，当前主办方）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatsOverviewVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 订单数（有效订单：status ∈ 1,2,3,4,6） */
    private Integer orderCount;

    /** 销量（票数，order_item 记录数） */
    private Integer soldCount;

    /** 销售额（元；退款中计入，已退款不计） */
    private BigDecimal salesAmount;

    /** 退票数（refund.status = 2 已退款） */
    private Integer refundCount;
}
