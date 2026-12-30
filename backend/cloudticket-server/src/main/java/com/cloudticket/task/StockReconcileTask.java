package com.cloudticket.task;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudticket.common.constant.CacheKey;
import com.cloudticket.mapper.OrderMapper;
import com.cloudticket.pojo.dto.StockDeductDTO;
import com.cloudticket.pojo.entity.Orders;
import com.cloudticket.pojo.enums.StockFlowStatus;
import com.cloudticket.service.StockService;
import jodd.time.TimeUtil;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 库存对账补偿任务（P3 兜底）
 * <p>
 * 解决：Redis 预扣成功，但消息最终消费失败（重试 3 次全失败 / 进程崩溃 / 消息丢失）
 * → 订单永远没落库，Redis 却已扣减 → 这些票"永久少卖"。
 * <p>
 * 判定：流水 status=DEDUCTED 且 time 超过 5 分钟 且 DB 无该 orderNo 订单
 * 动作：回补 Redis（库存 +qty、限购 -qty、证件 SREM、流水标 RELEASED）
 * <p>
 * 注意：与"超时取消"不同 —— 这里处理的是【订单没落库】，超时取处理【订单落了但没支付】。
 */
@Slf4j
@Component
public class StockReconcileTask {

    /** 预扣超过 5 分钟仍未落库 → 判定失败（正常落库是秒级） */
    private static final long TIMEOUT_MS = 5 * 60 * 1000;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private StockService stockService;

    @Autowired
    RedissonClient redissonClient;

    /** 每 5 分钟一轮；启动后立即执行一次 */
    @Scheduled(fixedDelay = 5 * 60 * 1000)
    public void reconcile() {
        int scanned = 0, released = 0, marked = 0;
        ScanOptions options = ScanOptions.scanOptions()
                .match(CacheKey.ORDER_STOCK + "*")
                .count(200)
                .build();
        try (Cursor<String> cursor = stringRedisTemplate.scan(options)) {
            while (cursor.hasNext()) {
                String key = cursor.next();
                Map<Object, Object> flow = stringRedisTemplate.opsForHash().entries(key);
                if (flow.isEmpty()) {
                    continue;
                }
                scanned++;

                // ① 只处理"已扣未落库"的流水
                if (!"DEDUCTED".equals(String.valueOf(flow.get("status")))) {
                    continue;
                }
                // ② 超时判定
                long time = Long.parseLong(String.valueOf(flow.get("time")));
                if (System.currentTimeMillis() - time < TIMEOUT_MS) {
                    continue;
                }
                // ③ 解析 orderNo / categoryId（key = order:stock:{orderNo}:{categoryId}）
                String suffix = key.substring(CacheKey.ORDER_STOCK.length());
                String[] parts = suffix.split(":");
                if (parts.length < 2) {
                    continue;
                }
                String orderNo = parts[0];
                Long categoryId = Long.valueOf(parts[1]);

                RLock rLock=redissonClient.getLock(CacheKey.ORDER_LOCK+orderNo);
                if (!rLock.tryLock()){
                    continue;
                }
                try {
                    //得到锁之后,进行二次查询,防止在上次查询和进入锁之前被修改流水
                    flow = stringRedisTemplate.opsForHash().entries(key);
                    if (flow.isEmpty()) {
                        continue;
                    }
                    if (!StockFlowStatus.DEDUCTED.name()
                            .equals(String.valueOf(flow.get("status")))) {
                        continue;
                    }

                    // ④ 订单已落库：只补标状态（避免下次重复扫）
                    if (orderMapper.exists(Wrappers.lambdaQuery(Orders.class)
                            .eq(Orders::getOrderNo, orderNo))) {
                        stringRedisTemplate.opsForHash().put(key, "status", "ORDERED");
                        marked++;
                        log.info("对账补标 ORDERED orderNo={} categoryId={}", orderNo, categoryId);
                        continue;
                    }

                    // ⑤ 无订单 → 回补（idCards 留空，rollback 内部从流水兜底读）
                    StockDeductDTO dto = StockDeductDTO.builder()
                            .orderNo(orderNo)
                            .categoryId(categoryId)
                            .sessionId(Long.valueOf(String.valueOf(flow.get("sessionId"))))
                            .qty(Integer.valueOf(String.valueOf(flow.get("qty"))))
                            .userId(Long.valueOf(String.valueOf(flow.get("userId"))))
                            .idCards(List.of())
                            .build();
                    int code = stockService.rollback(dto);
                    released++;
                    log.warn("对账回补（预扣超时未落库）orderNo={} categoryId={} code={}",
                            orderNo, categoryId, code);
                }finally {
                    if (rLock.isHeldByCurrentThread()){
                        rLock.unlock();
                    }
                }
            }
        } catch (Exception e) {
            log.error("对账补偿任务失败", e);   // 吞异常，不影响下一轮
        }
        log.info("对账补偿完成 scanned={} released={} marked={}", scanned, released, marked);
    }
}
