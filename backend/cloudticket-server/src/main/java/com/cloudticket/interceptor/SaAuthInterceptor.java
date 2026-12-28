package com.cloudticket.interceptor;

import cn.dev33.satoken.stp.StpLogic;
import com.cloudticket.common.context.BaseContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.Nullable;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.function.Consumer;

public class SaAuthInterceptor implements HandlerInterceptor {

    private final StpLogic stpLogic;
    private final Consumer<Long> afterLogin;

    public SaAuthInterceptor(StpLogic stpLogic){
        this(stpLogic, null);
    }

    public SaAuthInterceptor(StpLogic stpLogic,Consumer<Long> afterLogin){
        this.stpLogic=stpLogic;
        this.afterLogin=afterLogin;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod)) {
            return true;                       // 静态资源等非 Controller 直接放行（沿用原逻辑）
        }
        stpLogic.checkLogin();                 // 失败抛 NotLoginException，全局异常处理器接
        long userId = stpLogic.getLoginIdAsLong();
        BaseContext.setCurrentId(userId);
        if (afterLogin != null) {
            afterLogin.accept(userId);
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, @Nullable Exception ex) throws Exception {

        BaseContext.removeCurrentId();         // 必须清，防 TOMCAT 线程复用串号

    }
}
