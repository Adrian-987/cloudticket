package com.cloudticket.task;

import com.cloudticket.common.constant.CacheKey;
import com.cloudticket.mapper.StockMapper;
import com.cloudticket.pojo.dto.Remain;
import com.cloudticket.pojo.entity.SessionCategoryStock;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
@Slf4j
public class StockCalibrateTask {

    @Autowired
    StringRedisTemplate stringRedisTemplate;

    @Autowired
    StockMapper stockMapper;

    @Scheduled(cron = "0 0 0 * * ?")
    public void stockCalibrateTask(){
        long begin = System.currentTimeMillis();
        Set<Long> sids=new HashSet<>();
        sids.addAll(scanSessionIds(CacheKey.STOCK_MEMBER));
        sids.addAll(scanSessionIds(CacheKey.STOCK_REAL));
        if(sids.isEmpty()){
            log.info("双池校准：Redis 无场次库存键，跳过");
            return;
        }
        int fixedFields = 0;      // 修正/补齐的 field 数
        int removedFields = 0;    // 删除的多余 field 数
        int removedSessions = 0;  // 清理的不可售/无库存行场次数
        Map<Long,Map<Long, Remain>> map1=new HashMap<>();
        List<SessionCategoryStock> list=stockMapper.selectSellableStock(sids);
        for (SessionCategoryStock stock:list){
            int real=Math.max(0,(stock.getStock()-stock.getSoldCount()));
            int member=Math.max(0,(stock.getMemberStock()-stock.getSoldMemberCount()));
            map1.computeIfAbsent(stock.getSessionId(),k->new HashMap<>())
                    .put(stock.getCategoryId(),new Remain(real,member));
        }
        for (Long sid:sids){
            String realKey=CacheKey.STOCK_REAL+sid;
            String memberKey=CacheKey.STOCK_MEMBER+sid;
            if (!map1.containsKey(sid)){
                log.info("双池校准：清理不可售/无库存行场次库存 sid={} realKey={} memberKey={}", sid, realKey, memberKey);
                stringRedisTemplate.delete(List.of(realKey,memberKey));
                removedSessions++;
                continue;
            }
            Map<Object, Object> realNow   = stringRedisTemplate.opsForHash().entries(realKey);   // HGETALL
            Map<Object, Object> memberNow = stringRedisTemplate.opsForHash().entries(memberKey);
            Map<Long,Remain> map2=map1.getOrDefault(sid,Map.of());
            // ① DB 有该票档：Redis 缺字段或值不对 → HSET 成 DB 值
            for (Map.Entry<Long, Remain> e : map2.entrySet()) {
                String field = String.valueOf(e.getKey());
                if (fix(realKey, realNow, field, e.getValue().getReal())) fixedFields++;
                if (fix(memberKey, memberNow, field, e.getValue().getMember())) fixedFields++;
            }
            // ② Redis 多出来的票档字段（DB 没有）→ HDEL
            for (Object f : realNow.keySet()){
                if (!map2.containsKey(Long.valueOf(f.toString()))){
                    stringRedisTemplate.opsForHash().delete(realKey, f);
                    log.info("双池校准：删除多余票档 key={} field={} old={}", realKey, f, realNow.get(f));
                    removedFields++;
                }
            }
            for (Object f : memberNow.keySet()){
                if (!map2.containsKey(Long.valueOf(f.toString()))){
                    stringRedisTemplate.opsForHash().delete(memberKey, f);
                    log.info("双池校准：删除多余票档 key={} field={} old={}", memberKey, f, memberNow.get(f));
                    removedFields++;
                }
            }
        }
        log.info("双池校准完成 scannedSessions={} sellableSessions={} fixedFields={} removedFields={} removedSessionKeys={} costMs={}",
                sids.size(), map1.size(), fixedFields, removedFields, removedSessions, System.currentTimeMillis() - begin);
    }

    //用于修正db存在,而redis没有或者数据错误的情况,以各个场次的某一票档为单位
    private boolean fix(String key,Map<Object,Object> map,String field,Integer count){
        Object old=map.get(field);
        if (old==null||!String.valueOf(count).equals(old.toString())){
            stringRedisTemplate.opsForHash().put(key,field,String.valueOf(count));
            log.info("双池校准：修正 key={} field={} old={} new={}", key, field, old, count);
            return true;
        }
        return false;
    }

    private Set<Long> scanSessionIds(String prefix) {
        Set<Long> ids = new HashSet<>();
        ScanOptions options = ScanOptions.scanOptions()    //拼接查询scan参数.一次200条,通过规则返回所有的key(代替keys)
                .match(prefix + "*")   // 如 cloudticket:stock:real:*
                .count(200)
                .build();
        try (Cursor<String> cursor = stringRedisTemplate.scan(options)) {   // 必须关闭游标
            while (cursor.hasNext()) {       //循环游标
                String key = cursor.next();                  // cloudticket:stock:real:2004
                String suffix = key.substring(prefix.length());   // "2004"
                try {
                    ids.add(Long.valueOf(suffix));
                } catch (NumberFormatException ignore) { } // 防脏 key
            }
        }
        return ids;
    }
}
