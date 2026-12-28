package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * UV 趋势单日项（P6 HLL 统计：演出 UV / 全站 DAU 共用）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatsUvTrendItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 日期，格式 yyyy-MM-dd */
    private String date;

    /** 当日去重访客数 / 活跃用户数（无数据为 0） */
    private Integer uv;
}
