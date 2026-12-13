package com.cloudticket.config;


import com.cloudticket.handler.BroadcastHandler;
import com.cloudticket.handler.MerchantOrderHandler;
import com.cloudticket.interceptor.MerchantHandshakeInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {
    @Autowired
    BroadcastHandler broadcastHandler;
    @Autowired
    MerchantOrderHandler merchantOrderHandler;
    @Autowired
    MerchantHandshakeInterceptor merchantHandshakeInterceptor;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // 公开播报：不鉴权
        registry.addHandler(broadcastHandler, "/ws/broadcast")
                .setAllowedOriginPatterns("*");

        // 商户来单：握手时解析 token 拿 merchantId
        registry.addHandler(merchantOrderHandler, "/ws/merchant/order")
                .addInterceptors(merchantHandshakeInterceptor)
                .setAllowedOriginPatterns("*");
    }

}
