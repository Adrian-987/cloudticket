package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 全站近 7 日 UV（DAU）统计（平台端，P6 HLL）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatsDauVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 近 7 日去重活跃用户总数（7 天并集去重，不是每日相加） */
    private Integer totalUv7d;

    /** 每日趋势，固定 7 项（6 天前 ~ 今天，按日期升序） */
    private List<StatsUvTrendItemVO> trend;
}
