package com.cloudticket.controller.user;

import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.common.result.Result;
import com.cloudticket.pojo.dto.UserPointsLogPageQuery;
import com.cloudticket.pojo.vo.*;
import com.cloudticket.service.PointService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/user")
public class UserPointController {

    @Autowired
    PointService pointService;

    @PostMapping("/points/sign")
    public Result<UserSignResultVO> pointSign(){
        UserSignResultVO vo=pointService.pointSign();
        return Result.success(vo);
    }

    @GetMapping("/points/sign/calendar")
    public Result<UserSignCalendarVO> signCalendar(){
        UserSignCalendarVO vo=pointService.pointCalendar();
        return Result.success(vo);
    }

    @GetMapping("/points")
    public Result<UserPointsVO> pointInfo(){
        return Result.success(pointService.pointInfo());
    }

    @GetMapping("/points/logs")
    public Result<CursorPageResult<PointsLogVO>> pointLogs(UserPointsLogPageQuery query){
        return Result.success(pointService.pointLogs(query));
    }

    @GetMapping("/points/coupons")
    public Result<List<UserPointsCouponVO>> pointCoupons(){
        return Result.success(pointService.pointCoupons());
    }

    @PostMapping("/points/coupons/{couponId}/exchange")
    public Result<Long> pointExchange(@PathVariable Long couponId){
        Long id=pointService.pointExchange(couponId);
        return Result.success(id);
    }
}
