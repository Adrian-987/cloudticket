package com.cloudticket.service;

import com.cloudticket.pojo.vo.*;

import java.util.List;

public interface StatsService {
    StatsOverviewVO overview(String range);

    List<StatsTrendItemVO> trend(String range);

    /** Top10 演出（固定 10 条） */
    List<StatsTopItemVO> top(String range);
}
