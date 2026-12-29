package com.cloudticket.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudticket.common.constant.CacheKey;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.mapper.VenueMapper;
import com.cloudticket.pojo.entity.Venue;
import com.cloudticket.service.VenueGEOService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.geo.*;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.domain.geo.GeoReference;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Slf4j
public class VenueGEOServiceImpl implements VenueGEOService  {

    @Autowired
    VenueMapper venueMapper;

    @Autowired
    StringRedisTemplate stringRedisTemplate;
    @Override
    public void rebuildAll() {
        try {
            List<Venue> list=venueMapper.selectList(Wrappers.lambdaQuery(Venue.class)
                    .isNotNull(Venue::getLat)
                    .isNotNull(Venue::getLng));
            Map<String, Point> map = list.stream().collect(Collectors.toMap(v -> String.valueOf(v.getId()),
                    v -> new Point(v.getLng().doubleValue(), v.getLat().doubleValue())
            ));
            stringRedisTemplate.delete(CacheKey.GEO_VENUE);
            if (!map.isEmpty()){
                stringRedisTemplate.opsForGeo().add(CacheKey.GEO_VENUE,map);
            }
            log.info("场馆 GEO 索引重建完成：{} 个", map.size());
        }catch (Exception e){
            log.warn("场馆 GEO 索引重建失败，服务继续启动", e);
        }
    }

    @Override
    public void addVenue(Long venueId, BigDecimal lng, BigDecimal lat) {
        if (venueId==null||lng==null||lat==null){
            return;
        }
        try {
            stringRedisTemplate
                    .opsForGeo()
                    .add(CacheKey.GEO_VENUE,new Point(lng.doubleValue(),lat.doubleValue()),String.valueOf(venueId));
        }catch (Exception e){
            log.warn("场馆 GEO 索引写入失败 venueId={}", venueId, e);
        }
    }

    @Override
    public void removeVenue(Long venueId) {
        if (venueId==null){
            return;
        }
        try {
            stringRedisTemplate.opsForGeo().remove(CacheKey.GEO_VENUE, String.valueOf(venueId));
        } catch (Exception e) {
            log.warn("场馆 GEO 索引删除失败 venueId={}", venueId, e);
        }
    }

    @Override
    public List<VenueDistance> searchVenues(BigDecimal lng, BigDecimal lat, BigDecimal radiusKm, int limit) {
        //搜索需要key,圆心,距离计算方式,结果包含(距离,排序,数量限制)
        GeoResults<RedisGeoCommands.GeoLocation<String>> results=stringRedisTemplate
                .opsForGeo()
                .search(CacheKey.GEO_VENUE,
                        GeoReference.fromCoordinate(lng.doubleValue(),lat.doubleValue()),
                        new Distance(radiusKm.doubleValue(), Metrics.KILOMETERS),
                        RedisGeoCommands.GeoSearchCommandArgs.newGeoSearchArgs()
                                .includeDistance()
                                .sortAscending()
                                .limit(limit));
        if (results==null){
            return List.of();
        }
        List<VenueDistance> list=new ArrayList<>();
        for (GeoResult<RedisGeoCommands.GeoLocation<String>> r:results){
            VenueDistance venueDistance=new VenueDistance
                    (Long.valueOf(r.getContent().getName()),
                    BigDecimal.valueOf(r.getDistance().getValue())
                    .setScale(2, RoundingMode.HALF_UP));
            list.add(venueDistance);
        }
        return list;
    }
}
