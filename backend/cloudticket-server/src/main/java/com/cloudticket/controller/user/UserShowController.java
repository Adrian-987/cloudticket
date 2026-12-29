package com.cloudticket.controller.user;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.cloudticket.auth.StpUserUtil;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.common.result.PageResult;
import com.cloudticket.common.result.Result;
import com.cloudticket.pojo.dto.UserShowNearbyQuery;
import com.cloudticket.pojo.dto.UserShowPageQuery;
import com.cloudticket.pojo.vo.*;
import com.cloudticket.service.ShowService;
import com.cloudticket.service.UvService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/user")
public class UserShowController {

    @Autowired
    ShowService showService;

    @Autowired
    UvService uvService;

    /** 演出分类列表（游客可看，免登录） */
    @GetMapping("/shows/category-list")
    public Result<List<CategoryVO>> showCategory() {
        return Result.success(showService.categoryList());
    }

    @GetMapping("/shows/page")
    public Result<PageResult<UserShowVO>> showUserPage(UserShowPageQuery userShowPageQuery){
        PageResult<UserShowVO> pageResult=showService.showUserPage(userShowPageQuery);
        return Result.success(pageResult);
    }

    /** 演出详情（静态内容，游客可看） */
    @GetMapping("/shows/{id}")
    public Result<UserShowDetailVO> showDetail(@PathVariable Long id, HttpServletRequest request) {

        //演出的uv统计
        Long userId=null;
        if (StpUserUtil.stpLogic.isLogin()){
            userId=StpUserUtil.stpLogic.getLoginIdAsLong();
        }
        uvService.recordShowUV(id,userId,getClientIp(request));

        UserShowDetailVO data = showService.showUserDetail(id);
        return Result.success(data);
    }

    @GetMapping("/sessions/{sessionId}/categories")
    @SentinelResource(value = "sessionStock", blockHandler = "stockBlocked")
    public Result<SessionStockVO> showUserStock(@PathVariable Long sessionId){
        SessionStockVO sessionStockVO=showService.showUserStock(sessionId);
        return Result.success(sessionStockVO);
    }

    /** 热点参数限流兜底（方法名与 @SentinelResource.blockHandler 一致，签名 = 原参数 + BlockException） */
    public Result<SessionStockVO> stockBlocked(Long sessionId, BlockException e) {
        throw new BaseException("当前场次太火爆，请稍后再试");   // 也会被全局处理器接住
    }

    @GetMapping("/shows/hot")
    public Result<List<UserShowVO>> showHot(){
        List<UserShowVO> showHotVO=showService.showHot();
        return Result.success(showHotVO);
    }

    @PostMapping("/remind/{showId}")
    public Result<LocalDateTime> remind(@PathVariable Long showId){
        LocalDateTime time=showService.remind(showId);
        return Result.success(time);
    }

    // Controller：
    @DeleteMapping("/remind/{showId}")
    public Result<Void> cancelRemind(@PathVariable Long showId) {
        showService.cancelRemind(showId);
        return Result.success();
    }

    /** 附近演出（免登录：/user/shows/* 白名单已覆盖） */
    @GetMapping("/shows/nearby")
    public Result<PageResult<UserShowNearbyVO>> showNearby(UserShowNearbyQuery query) {
        return Result.success(showService.showNearby(query));
    }

    private String getClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");     // 经过 Nginx 代理时，真实 IP 在这里
        if (xff != null && !xff.isBlank()) {
            for (String ip : xff.split(",")) {
                if (!ip.isBlank() && !"unknown".equalsIgnoreCase(ip.trim())) {
                    return ip.trim();
                }
            }
        }
        return request.getRemoteAddr();                        // 直连时直接用这个
    }
}
