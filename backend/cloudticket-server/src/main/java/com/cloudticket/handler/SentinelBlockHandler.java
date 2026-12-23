package com.cloudticket.handler;

import com.alibaba.csp.sentinel.adapter.spring.webmvc_v6x.callback.BlockExceptionHandler;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.alibaba.csp.sentinel.slots.block.degrade.DegradeException;
import com.alibaba.csp.sentinel.slots.block.flow.FlowException;
import com.alibaba.csp.sentinel.slots.block.flow.param.ParamFlowException;
import com.alibaba.fastjson.JSON;
import com.cloudticket.common.result.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SentinelBlockHandler implements BlockExceptionHandler {
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, String resourceName, BlockException e) throws Exception {
        log.warn("Sentinel 拦截 resource={} type={}", resourceName, e.getClass().getSimpleName());
        String msg = switch (e) {
            case FlowException f -> "系统繁忙，请稍后再试";
            case ParamFlowException p -> "当前场次太火爆，请稍后再试";
            case DegradeException d -> "服务繁忙，请稍后再试";
            default -> "请求被限制，请稍后再试";
        };
        response.setStatus(200);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(JSON.toJSONString(Result.error(msg)));
    }
}
