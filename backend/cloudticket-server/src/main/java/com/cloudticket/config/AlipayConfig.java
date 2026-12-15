package com.cloudticket.config;

import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AlipayConfig {

    @Bean
    public AlipayClient alipayClient(AlipayProperties props) {
        DefaultAlipayClient client = new DefaultAlipayClient(
                props.getGateway(),        // 沙箱网关
                props.getAppId(),          // APPID
                props.getAppPrivateKey(),  // 你的私钥（签名用）
                "json",                    // 响应格式
                "UTF-8",                   // 编码
                props.getAlipayPublicKey(),// 支付宝公钥（验回调）
                "RSA2"                     // 签名类型
        );
        client.setConnectTimeout(3000);   // 连接 3 秒
        client.setReadTimeout(5000);      // 读 5 秒（支付宝最慢也就几秒）

        return client;
    }


}
