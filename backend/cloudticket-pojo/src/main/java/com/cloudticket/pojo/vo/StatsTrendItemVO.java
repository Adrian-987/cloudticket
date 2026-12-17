package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 数据面板·销量趋势（按日，无数据补 0）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatsTrendItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 日期 yyyy-MM-dd */
    private String date;

    /** 当日订单数 */
    private Integer orderCount;

    /** 当日销量（票数） */
    private Integer soldCount;

    /** 当日销售额（元） */
    private BigDecimal salesAmount;
}
