package com.cloudticket.config;

import com.alibaba.csp.sentinel.adapter.spring.webmvc_v6x.SentinelWebInterceptor;
import com.alibaba.csp.sentinel.adapter.spring.webmvc_v6x.config.SentinelWebMvcConfig;
import com.cloudticket.auth.StpAdminUtil;
import com.cloudticket.auth.StpMerchantUtil;
import com.cloudticket.auth.StpUserUtil;
import com.cloudticket.handler.SentinelBlockHandler;
import com.cloudticket.interceptor.SaAuthInterceptor;
import com.cloudticket.service.UvService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

//实现这个接口,重写部分mvc的配置,主要是拦截器配置和跨域访问权限
//拦截器的配置一定在webmvcConfig
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    UvService uvService;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {

        SentinelWebMvcConfig config = new SentinelWebMvcConfig();
        config.setBlockExceptionHandler(new SentinelBlockHandler());
        registry.addInterceptor(new SentinelWebInterceptor(config)).addPathPatterns("/**");

        registry.addInterceptor(new SaAuthInterceptor(StpUserUtil.stpLogic, uvService::recordDau))
                .addPathPatterns("/user/**")
                .excludePathPatterns("/user/auth/login", "/user/auth/register",
                        "/user/shows/*", "/user/sessions/**", "/user/pay/notify");

        registry.addInterceptor(new SaAuthInterceptor(StpMerchantUtil.stpLogic))
                .addPathPatterns("/merchant/**")
                .excludePathPatterns("/merchant/auth/login");

        registry.addInterceptor(new SaAuthInterceptor(StpAdminUtil.stpLogic))
                .addPathPatterns("/admin/**")
                .excludePathPatterns("/admin/auth/login");
    }

    // 通过CORS,实现跨域资源共享,实现前后端分离
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*");
    }
}
