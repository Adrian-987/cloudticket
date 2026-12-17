package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 数据面板·Top10 演出（按销售额降序）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatsTopItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 演出 id */
    private Long showId;

    /** 演出名称 */
    private String showTitle;

    /** 销售额（元） */
    private BigDecimal salesAmount;
}
