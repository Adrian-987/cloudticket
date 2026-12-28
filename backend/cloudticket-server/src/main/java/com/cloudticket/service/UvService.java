package com.cloudticket.service;

import com.cloudticket.pojo.vo.StatsDauVO;
import com.cloudticket.pojo.vo.StatsUvVO;

public interface UvService {
    void recordShowUV(Long id, Long userId, String clientIp);
    void recordDau(Long userId);

    StatsUvVO statsUV(Long showId);

    StatsDauVO statsDau();
}
