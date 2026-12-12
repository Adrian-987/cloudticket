package com.cloudticket.config;

import java.util.concurrent.ThreadPoolExecutor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.TimeUnit;

@Configuration
public class ThreadPoolConfig {

    @Bean("mqSendExecutor")
    public ThreadPoolExecutor mqSendExecutor(){
        return new ThreadPoolExecutor(
                5, 10, 60L, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(500),                    // 有界！
                new ThreadFactory() {                               // 线程命名
                    private final AtomicInteger n = new AtomicInteger();
                    @Override
                    public Thread newThread(Runnable r) {
                        return new Thread(r, "mq-send-" + n.incrementAndGet());
                    }
                },
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
    }

    /** WebSocket 播报：可丢 → DiscardOldest */
    @Bean("broadcastExecutor")
    public ThreadPoolExecutor broadcastExecutor() {
        return new ThreadPoolExecutor(
                2, 4, 60L, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(1000),
                new ThreadFactory() {
                    private final AtomicInteger n = new AtomicInteger();
                    @Override
                    public Thread newThread(Runnable r) {
                        return new Thread(r, "broadcast-" + n.incrementAndGet());
                    }
                },
                new ThreadPoolExecutor.DiscardOldestPolicy());
    }

    /**
     * 容器关闭时优雅停池：先停止接收新任务，再等待已提交任务执行完（最多 30 秒）。
     * 避免服务停止时正在发送的消息被直接杀掉。
     * 通过springboot关闭时自动调用
     */
    @PreDestroy
    public void shutdown() throws InterruptedException {
        mqSendExecutor().shutdown();
        broadcastExecutor().shutdown();
        // 注意：@Bean 方法再次调用会返回同一个单例，这里仅为可读性；实际可用注入字段
        if (!mqSendExecutor().awaitTermination(30, TimeUnit.SECONDS)) {
            mqSendExecutor().shutdownNow();
        }
        if (!broadcastExecutor().awaitTermination(30, TimeUnit.SECONDS)) {
            broadcastExecutor().shutdownNow();
        }
    }
}
