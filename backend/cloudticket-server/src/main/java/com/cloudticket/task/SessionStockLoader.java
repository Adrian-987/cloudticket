package com.cloudticket.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cloudticket.common.constant.CacheKey;
import com.cloudticket.mapper.StockMapper;
import com.cloudticket.pojo.entity.SessionCategoryStock;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Slf4j
public class SessionStockLoader {

    @Autowired
    StockMapper stockMapper;

    @Autowired
    RedisTemplate redisTemplate;

    /** 把某场次的库存从 DB 装载到 Redis（开售前/手动触发） */
    public void loadSessionStock(Long sessionId) {
        String key1 = CacheKey.STOCK_REAL + sessionId;
        String key2=CacheKey.STOCK_MEMBER+sessionId;
        if (redisTemplate.hasKey(key1)&&redisTemplate.hasKey(key2)) {
            log.info("库存已装载，跳过 sessionId={}", sessionId);
            return;                       // ← 防重复装载（关键）
        }
        List<SessionCategoryStock> list = stockMapper.selectList(
                new LambdaQueryWrapper<SessionCategoryStock>()
                        .eq(SessionCategoryStock::getSessionId, sessionId));
        for (SessionCategoryStock s : list) {
            int real = s.getStock() - s.getSoldCount();              // 公开池余量
            int member = s.getMemberStock() - s.getSoldMemberCount(); // 会员池余量
            redisTemplate.opsForHash().put(key1,
                    String.valueOf(s.getCategoryId()), String.valueOf(real));
            redisTemplate.opsForHash().put(key2,
                    String.valueOf(s.getCategoryId()), String.valueOf(member));
        }
        log.info("库存装载完成 sessionId={} 票档数={}", sessionId, list.size());
    }

    public void clearSessionStock(Long sessionId) {
        try {
            redisTemplate.delete(List.of(
                    CacheKey.STOCK_MEMBER + sessionId,
                    CacheKey.STOCK_REAL + sessionId,
                    CacheKey.IDCARD + sessionId,
                    CacheKey.LIMIT + sessionId));      // Hash 版：一次 DEL
            log.info("场次库存清理 sessionId={}", sessionId);
        } catch (Exception e) {
            log.error("场次库存清理失败 sessionId={}", sessionId, e);
        }
    }
}
