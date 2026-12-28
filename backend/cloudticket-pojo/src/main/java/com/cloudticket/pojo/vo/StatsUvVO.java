package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 演出近 7 日 UV 统计（主办方端，P6 HLL）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatsUvVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 演出 id */
    private Long showId;

    /** 近 7 日去重访客总数（7 天并集去重，不是每日相加） */
    private Integer totalUv7d;

    /** 每日趋势，固定 7 项（6 天前 ~ 今天，按日期升序） */
    private List<StatsUvTrendItemVO> trend;
}
