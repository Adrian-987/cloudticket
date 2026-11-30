package com.cloudticket.aspect;

import com.cloudticket.common.context.BaseContext;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 接口日志切面：
 *  ① 写操作（非 GET/OPTIONS/HEAD）：记 INFO（成功/失败 + 耗时 + 操作人）
 *  ② 只读接口（GET）：仅超过 200ms 记 WARN（慢接口告警）
 */
@Slf4j
@Aspect
@Component
public class ApiCostAspect {

    /** 慢接口阈值（毫秒） */
    private static final long SLOW_THRESHOLD_MS = 200;

    @Around("execution(* com.cloudticket.controller..*.*(..))")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.currentTimeMillis();
        MethodSignature sig = (MethodSignature) pjp.getSignature();
        String op = sig.getDeclaringType().getSimpleName() + "." + sig.getName();
        boolean write = isWriteOp();

        try {
            Object result = pjp.proceed();
            long cost = System.currentTimeMillis() - start;
            if (write) {
                log.info("写操作 {} 成功 {}ms 操作人={}", op, cost, currentUserId());
            } else if (cost > SLOW_THRESHOLD_MS) {
                log.warn("慢接口 {} {}ms", op, cost);
            }
            return result;
        } catch (Throwable e) {
            if (write) {
                log.warn("写操作 {} 失败: {} 操作人={}", op, e.getMessage(), currentUserId());
            }
            throw e;
        }
    }

    /** 非 GET/OPTIONS/HEAD 视为写操作（增删改） */
    private boolean isWriteOp() {
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return false;
        }
        String method = attrs.getRequest().getMethod();
        return !"GET".equalsIgnoreCase(method)
                && !"OPTIONS".equalsIgnoreCase(method)
                && !"HEAD".equalsIgnoreCase(method);
    }

    /** 当前登录用户 ID（未登录接口返回 "-"） */
    private String currentUserId() {
        try {
            Long id = BaseContext.getCurrentId();
            return id == null ? "-" : String.valueOf(id);
        } catch (Exception e) {
            return "-";
        }
    }
}
