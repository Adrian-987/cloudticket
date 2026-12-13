package com.cloudticket.handler;

import com.google.common.util.concurrent.RateLimiter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Deque;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 用于websocket广播播报下单消息
 */
@Slf4j
@Component
public class BroadcastHandler extends TextWebSocketHandler {

    private static final Set<WebSocketSession> SESSIONS = ConcurrentHashMap.newKeySet();
    private static final Deque<String> RECENT = new ConcurrentLinkedDeque<>();
    private static final int MAX_RECENT = 20;

    private final RateLimiter limiter=RateLimiter.create(3.0);

    @Autowired
    @Qualifier("broadcastExecutor")
    ThreadPoolExecutor broadcastExecutor;

    //新建立的连接,加入sesion池,先遍历已有的消息发送
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        SESSIONS.add(session);
        for (String text:RECENT){
            try {
                send(session,text);
            }catch (Exception e){
                return;
            }
        }
        log.info("播报连接建立 id={} 当前在线={}", session.getId(), SESSIONS.size());
    }

    //关闭时清session池
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        SESSIONS.remove(session);
    }

    //消费者调用写websocket,用自定义线程池写
    public void  publish(String text){
        if(!limiter.tryAcquire()){
            return;
        }
        RECENT.addFirst(text);
        if (RECENT.size()>MAX_RECENT){
            RECENT.pollLast();
        }
        broadcastExecutor.execute(()->{
            for (WebSocketSession webSocketSession:SESSIONS){
                try {
                    send(webSocketSession,text);
                } catch (IOException ignored) {
                }
            }
        });
    }

    //写方法,用本地锁,防止一个jvm的多线程
    /** 同一 session 并发写会抛异常 → 必须加锁 */
    private void send(WebSocketSession session, String text) throws IOException {
        synchronized (session) {
            session.sendMessage(new TextMessage(text));
        }
    }


}
