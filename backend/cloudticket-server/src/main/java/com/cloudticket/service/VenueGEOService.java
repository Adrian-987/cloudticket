package com.cloudticket.service;

import java.math.BigDecimal;
import java.util.List;

public interface VenueGEOService {
    /** 场馆到查询点的距离 */
    record VenueDistance(Long venueId, BigDecimal distanceKm) {}

    /** 启动全量重建：清空后把有坐标的场馆全部写进 Redis（幂等） */
    void rebuildAll();

    /** 新增/修改场馆坐标（GEOADD，同 member 覆盖） */
    void addVenue(Long venueId, BigDecimal lng, BigDecimal lat);

    /** 移除场馆（ZREM） */
    void removeVenue(Long venueId);

    /** 查半径内场馆，按距离升序返回；limit 由调用方传（最多 200） */
    List<VenueDistance> searchVenues(BigDecimal lng, BigDecimal lat, BigDecimal radiusKm, int limit);
}
