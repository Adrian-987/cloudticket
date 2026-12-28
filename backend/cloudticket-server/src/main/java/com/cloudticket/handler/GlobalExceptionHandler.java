package com.cloudticket.handler;

import cn.dev33.satoken.exception.NotLoginException;
import com.cloudticket.common.context.BaseContext;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.common.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

/**
 * 全局异常处理：任何异常都翻译为统一 Result 结构。
 * 约定：业务异常 HTTP 200 + code=0（前端按 body 弹提示）；
 *      请求体不合法 400；未预期异常 500（状态码本身是信号）。
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(BaseException.class)
    public Result<Void> baseExceptionHandler(BaseException ex) {
        // 兜底记录（Service 关键节点也会记带业务 ID 的 WARN）
        log.warn("业务异常: {}", ex.getMessage());
        return Result.error(ex.getMessage());
    }

    //用于接收dto的参数错误错误抛出异常,不进入controller
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> validExceptionHandler(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return Result.error(msg);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> notReadableExceptionHandler(HttpMessageNotReadableException ex) {
        log.warn("请求体解析失败: {}", ex.getMessage());
        return Result.error("请求参数格式不正确");
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Void> unexpectedExceptionHandler(Exception ex) {
        // 系统异常：ERROR + 堆栈 + 操作人（ThreadLocal 仍在当前请求线程，可读）
        log.error("未预期异常 userId={}", currentUserId(), ex);
        return Result.error("系统繁忙，请稍后重试");
    }

    /** 当前登录用户 ID（未登录返回 "-"） */
    private String currentUserId() {
        try {
            Long id = BaseContext.getCurrentId();
            return id == null ? "-" : String.valueOf(id);
        } catch (Exception e) {
            return "-";
        }
    }

    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Result<Void> handleNoResource(NoResourceFoundException e) {
        return Result.error("接口不存在");
    }

    @ExceptionHandler(NotLoginException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public Result<Void> notLoginHandle(NotLoginException e){
        String msg=switch (e.getType()) {
            case NotLoginException.NOT_TOKEN, NotLoginException.INVALID_TOKEN -> "请先登录";
            case NotLoginException.TOKEN_TIMEOUT -> "登录已过期，请重新登录";
            case NotLoginException.TOKEN_FREEZE -> "长时间未操作，请重新登录";
            case NotLoginException.BE_REPLACED   -> "账号已在其它设备登录，请重新登录";
            case NotLoginException.KICK_OUT      -> "您已被强制下线，请重新登录";
            default -> "请先登录";
        };
        return Result.error(msg);
    }
}
