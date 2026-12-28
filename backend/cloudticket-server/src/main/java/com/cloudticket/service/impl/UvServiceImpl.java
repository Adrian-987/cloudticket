package com.cloudticket.service.impl;

import com.cloudticket.common.constant.CacheKey;
import com.cloudticket.common.context.BaseContext;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.mapper.ShowInfoMapper;
import com.cloudticket.pojo.entity.ShowInfo;
import com.cloudticket.pojo.vo.StatsDauVO;
import com.cloudticket.pojo.vo.StatsUvTrendItemVO;
import com.cloudticket.pojo.vo.StatsUvVO;
import com.cloudticket.service.UvService;
import com.github.benmanes.caffeine.cache.Cache;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class UvServiceImpl implements UvService {

    private static final int UV_TTL_DAYS = 7;
    /** key 里的日期：yyyyMMdd */
    private static final DateTimeFormatter KEY_DATE = DateTimeFormatter.BASIC_ISO_DATE;


    @Autowired
    StringRedisTemplate stringRedisTemplate;

    @Autowired
    ShowInfoMapper showInfoMapper;

    @Override
    public void recordShowUV(Long id, Long userId, String clientIp) {
       String member=userId!=null?"u:"+userId:"ip:"+clientIp;
       String key= CacheKey.UV_SHOW+id+":"+ LocalDate.now().format(KEY_DATE);
       addUV(key,member);
    }

    @Override
    public void recordDau(Long userId) {
        String key = CacheKey.UV_DAU + LocalDate.now().format(KEY_DATE);
        addUV(key, String.valueOf(userId));
    }

    @Override
    public StatsUvVO statsUV(Long showId) {
        //校验演出归属
        Long merchantId= BaseContext.getCurrentId();
        ShowInfo showInfo = showInfoMapper.selectById(showId);
        if (showInfo==null||!showInfo.getMerchantId().equals(merchantId)){
            throw new BaseException("演出不存在");
        }
        //得到key
        String prefix=CacheKey.UV_SHOW+showId+":";
        LocalDate today=LocalDate.now();
        List<String> keys=last7Keys(prefix,today);
        try {
            List<StatsUvTrendItemVO> list=new ArrayList<>();
            for (int i=0;i<7;i++){
                Long uv=stringRedisTemplate.opsForHyperLogLog().size(keys.get(i));
                list.add(StatsUvTrendItemVO.builder()
                        .date(today.minusDays(6-i).toString())
                        .uv(uv==null?0:uv.intValue())
                        .build());
            }
            Long total = stringRedisTemplate.opsForHyperLogLog()
                    .size(keys.toArray(new String[0]));                               // 7 key 并集去重
            return StatsUvVO.builder()
                    .showId(showId)
                    .totalUv7d(total == null ? 0 : total.intValue())
                    .trend(list)
                    .build();
        }catch (Exception e){
            log.warn("查询演出 UV 失败 showId={}", showId, e);
            return StatsUvVO.builder().showId(showId).totalUv7d(0).trend(List.of()).build();
        }
    }

    @Override
    public StatsDauVO statsDau() {
        LocalDate today=LocalDate.now();
        List<String> keys=last7Keys(CacheKey.UV_DAU,today);
        try {
            List<StatsUvTrendItemVO> trend = new ArrayList<>(7);
            for (int i = 0; i < 7; i++) {
                Long uv = stringRedisTemplate.opsForHyperLogLog().size(keys.get(i));
                trend.add(StatsUvTrendItemVO.builder()
                        .date(today.minusDays(6 - i).toString())
                        .uv(uv == null ? 0 : uv.intValue())
                        .build());
            }
            Long total = stringRedisTemplate.opsForHyperLogLog().size(keys.toArray(new String[0]));
            return StatsDauVO.builder()
                    .totalUv7d(total == null ? 0 : total.intValue())
                    .trend(trend)
                    .build();
        } catch (Exception e) {
            log.warn("查询全站 UV 失败", e);
            return StatsDauVO.builder().totalUv7d(0).trend(List.of()).build();
        }
    }


    private void addUV(String key, String member) {
        try {
            stringRedisTemplate.opsForHyperLogLog().add(key,member);
            stringRedisTemplate.expire(key,UV_TTL_DAYS, TimeUnit.DAYS);
        }catch (Exception e){
            log.warn("UV 写入失败 key={} member={}", key, member, e);
        }
    }

    /** 近 7 日 key：today-6 ~ today，升序 */
    private List<String> last7Keys(String prefix, LocalDate today) {
        List<String> keys = new ArrayList<>(7);
        for (int i = 6; i >= 0; i--) {
            keys.add(prefix + today.minusDays(i).format(KEY_DATE));
        }
        return keys;
    }

}
