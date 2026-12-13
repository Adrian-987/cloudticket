package com.cloudticket.handler;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Component
public class MerchantOrderHandler extends TextWebSocketHandler {

    //一个存储对应商户的session集合(多浏览器多端可能存在多个session),一个是对应的10s的数据
    private static final Map<Long, Set<WebSocketSession>> SESSIONS = new ConcurrentHashMap<>();
    private static final Map<Long, Stats> STATS = new ConcurrentHashMap<>();
    /**
     * 用于流程防止并发覆盖
     * 自己加的标志：false=空闲，true=正在 flush */
    private final AtomicBoolean flushing = new AtomicBoolean(false);

    @Autowired
    @Qualifier("broadcastExecutor")
    ThreadPoolExecutor broadcastExecutor;

    //新的商户连接创建加入
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Long merchantId = (Long) session.getAttributes().get("merchantId");
        if (merchantId==null){
            return;
        }
        SESSIONS.computeIfAbsent(merchantId,o->
            ConcurrentHashMap.newKeySet()
        ).add(session);
        log.info("商户来单连接建立 merchantId={} 在线={}", merchantId, SESSIONS.get(merchantId).size());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        Long merchantId = (Long) session.getAttributes().get("merchantId");
        if (merchantId==null){
            return;
        }
        Set<WebSocketSession> sessions = SESSIONS.get(merchantId);
        if (sessions == null) {
            return;
        }
        sessions.remove(session);
        if (sessions.isEmpty()) {
            SESSIONS.remove(merchantId);
        }
    }

    //消费者调用写入
    public void addOrder(Long merchantId, BigDecimal amount){
        if (merchantId==null){
            return;
        }
        STATS.computeIfAbsent(merchantId,o->new Stats()).add(amount);
    }

    //定时任务10s刷新一次,先检查是否定时任务被占用
    @Scheduled(fixedRate = 10_000)
    public void flush(){
        if (!flushing.compareAndSet(false, true)) {
            log.info("上一轮 flush 还没结束，本轮跳过");
            return;
        }
        broadcastExecutor.execute(this::doFlush);        // 丢线程池
    }

    private void doFlush() {
        try {
            STATS.forEach((merchantId,stats)->{
                //用快照并删除原数据的方式保证数据安全
                Stats newstats = stats.takeAndReset();
                if (newstats.getCount() == 0) {
                    return;                       // 这 10 秒没来单 → 不推空消息
                }
                Set<WebSocketSession> set = SESSIONS.get(merchantId);
                if (set==null||set.isEmpty()){
                    return;
                }
                String text= "10 秒新增 " + newstats.getCount() + " 单，¥" + newstats.getAmount();
                for (WebSocketSession s:set){
                    try {
                        synchronized (s) {
                            s.sendMessage(new TextMessage(text));
                        }
                    } catch (IOException ignored) {
                    }
                }
            });
        } finally {
            flushing.set(false);
        }
    }

    //内部类,存储商户的订单信息
    @Data
    public static class Stats {
        private int count;
        private BigDecimal amount = BigDecimal.ZERO;

        public synchronized void add(BigDecimal a) {
            count++;
            amount = amount.add(a);
        }

        public synchronized Stats takeAndReset() {
            Stats r = new Stats();
            r.count = count;
            r.amount = amount;
            count = 0;
            amount = BigDecimal.ZERO;
            return r;
        }
    }
}
