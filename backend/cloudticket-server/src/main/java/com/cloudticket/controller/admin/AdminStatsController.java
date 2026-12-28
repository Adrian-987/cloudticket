package com.cloudticket.controller.admin;

import com.cloudticket.common.result.Result;
import com.cloudticket.pojo.vo.StatsDauVO;
import com.cloudticket.service.StatsService;
import com.cloudticket.service.UvService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin")
public class AdminStatsController {

    @Autowired
    UvService uvService;


    @GetMapping("/stats/uv")
    public Result<StatsDauVO> statsDau(){
        return Result.success(uvService.statsDau());
    }
}
