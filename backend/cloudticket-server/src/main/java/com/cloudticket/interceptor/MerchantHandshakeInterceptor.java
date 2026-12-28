package com.cloudticket.interceptor;

import com.cloudticket.auth.StpMerchantUtil;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Component
public class MerchantHandshakeInterceptor implements HandshakeInterceptor {

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {
        // 浏览器 WebSocket 不能设 header → token 只能放 query：?token=xxx
        String token = UriComponentsBuilder.fromUri(request.getURI())
                .build().getQueryParams().getFirst("token");
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            Object obj = StpMerchantUtil.stpLogic.getLoginIdByToken(token);
            if (obj == null) {
                return false;                       // token 无效/过期/被冻结 → 拒绝
            }
            // Sa-Token 从 Redis 读出的 loginId 是字符串，统一转 long
            Long merchantId = Long.parseLong(obj.toString());
            attributes.put("merchantId", merchantId);
            return true;
        } catch (Exception e) {
            return false;   // 拒绝握手
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Exception exception) {

    }
}
