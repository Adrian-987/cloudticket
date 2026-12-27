package com.cloudticket.controller.user;

import com.cloudticket.common.result.Result;
import com.cloudticket.pojo.vo.UserSignCalendarVO;
import com.cloudticket.pojo.vo.UserSignResultVO;
import com.cloudticket.service.PointService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}
