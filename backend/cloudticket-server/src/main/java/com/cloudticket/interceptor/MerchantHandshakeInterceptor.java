package com.cloudticket.interceptor;

import com.cloudticket.common.util.JwtUtil;
import com.cloudticket.config.JwtProperties;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Component
public class MerchantHandshakeInterceptor implements HandshakeInterceptor {

    @Autowired
    JwtProperties jwtProperties;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {
        // 浏览器 WebSocket 不能设 header → token 只能放 query：?token=xxx
        String token = UriComponentsBuilder.fromUri(request.getURI())
                .build().getQueryParams().getFirst("token");
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            // 用商户密钥校验，取 claim merchantId（复用项目 JwtUtil）
            Claims claims = JwtUtil.parse(token, jwtProperties.getMerchant().getSecret());
            Object obj = claims.get("merchantId");
            if (!(obj instanceof Number number)) {
                return false;                       // claim 不存在或类型不对 → 拒绝
            }
            Long merchantId = number.longValue();    // JSON 数字可能是 Integer，统一用 longValue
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
