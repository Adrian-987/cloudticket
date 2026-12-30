package com.cloudticket.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cloudticket.common.constant.CacheKey;
import com.cloudticket.mapper.OrderItemMapper;
import com.cloudticket.mapper.StockMapper;
import com.cloudticket.pojo.entity.SessionCategoryStock;
import com.cloudticket.pojo.vo.CategoryUserCountVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class SessionStockLoader {

    @Autowired
    StockMapper stockMapper;

    @Autowired
    OrderItemMapper orderItemMapper;

    @Autowired
    StringRedisTemplate stringRedisTemplate;

    /** 把某场次的库存从 DB 装载到 Redis（开售前/手动触发） */
    public void loadSessionStock(Long sessionId) {
        if (loadIfNeeded(sessionId)) {
            log.info("库存装载完成 sessionId={}", sessionId);
        }
    }

    // 巡检按场次计数，已有双池或没有票档时不算新增。
    boolean loadIfNeeded(Long sessionId) {
        String key1 = CacheKey.STOCK_REAL + sessionId;
        String key2=CacheKey.STOCK_MEMBER+sessionId;
        if (stringRedisTemplate.hasKey(key1)&&stringRedisTemplate.hasKey(key2)) {
            return false;
        }
        List<SessionCategoryStock> list = stockMapper.selectList(
                new LambdaQueryWrapper<SessionCategoryStock>()
                        .eq(SessionCategoryStock::getSessionId, sessionId));
        for (SessionCategoryStock s : list) {
            int real = s.getStock() - s.getSoldCount();              // 公开池余量
            int member = s.getMemberStock() - s.getSoldMemberCount(); // 会员池余量
            stringRedisTemplate.opsForHash().put(key1,
                    String.valueOf(s.getCategoryId()), String.valueOf(real));
            stringRedisTemplate.opsForHash().put(key2,
                    String.valueOf(s.getCategoryId()), String.valueOf(member));
        }
        // 历史限购装载（field = "票档:用户"，与 Lua 的 limitField 格式一致）
        List<CategoryUserCountVO> history = orderItemMapper.selectHistoryLimit(sessionId);
        if (!history.isEmpty()) {
            Map<String, String> limitMap = new HashMap<>();
            for (CategoryUserCountVO h : history) {
                limitMap.put(h.getCategoryId() + ":" + h.getUserId(), String.valueOf(h.getCnt()));
            }
            stringRedisTemplate.opsForHash().putAll(CacheKey.LIMIT + sessionId, limitMap);
        }
        return !list.isEmpty();
    }

    public void clearSessionStock(Long sessionId) {
        try {
            if (clearIfPresent(sessionId)) {
                log.info("场次库存清理 sessionId={}", sessionId);
            }
        } catch (Exception e) {
            log.error("场次库存清理失败 sessionId={}", sessionId, e);
        }
    }

    // 一次 DEL 可能删除多个键，同一场次最多计一次。
    boolean clearIfPresent(Long sessionId) {
        Long deleted = stringRedisTemplate.delete(List.of(
                CacheKey.STOCK_MEMBER + sessionId,
                CacheKey.STOCK_REAL + sessionId,
                CacheKey.IDCARD + sessionId,
                CacheKey.LIMIT + sessionId));
        return deleted != null && deleted > 0;
    }
}
