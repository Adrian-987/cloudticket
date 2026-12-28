package com.cloudticket.controller.merchant;

import com.cloudticket.common.result.Result;
import com.cloudticket.pojo.vo.StatsOverviewVO;
import com.cloudticket.pojo.vo.StatsTopItemVO;
import com.cloudticket.pojo.vo.StatsTrendItemVO;
import com.cloudticket.pojo.vo.StatsUvVO;
import com.cloudticket.service.StatsService;
import com.cloudticket.service.UvService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/merchant")
public class MerchantStatsController {
    @Autowired
    StatsService statsService;

    @Autowired
    UvService uvService;

    @GetMapping("/stats/overview")
    public Result<StatsOverviewVO> overview(String range){
        StatsOverviewVO statsOverviewVO=statsService.overview(range);
        return Result.success(statsOverviewVO);
    }

    @GetMapping("/stats/trend")
    public Result<List<StatsTrendItemVO>> trend(String range){
        List<StatsTrendItemVO> list=statsService.trend(range);
        return Result.success(list);
    }

    @GetMapping("/stats/top")
    public Result<List<StatsTopItemVO>> top(String range){
        return Result.success(statsService.top(range));
    }

    @GetMapping("/stats/uv")
    public Result<StatsUvVO> statsUV(Long showId){
        StatsUvVO statsUvVO=uvService.statsUV(showId);
        return Result.success(statsUvVO);
    }
}
