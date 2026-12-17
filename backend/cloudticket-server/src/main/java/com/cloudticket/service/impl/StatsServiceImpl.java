package com.cloudticket.service.impl;

import com.cloudticket.common.context.BaseContext;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.mapper.StatsMapper;
import com.cloudticket.pojo.vo.StatsOverviewVO;
import com.cloudticket.pojo.vo.StatsTopItemVO;
import com.cloudticket.pojo.vo.StatsTrendItemVO;
import com.cloudticket.service.StatsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StatsServiceImpl implements StatsService {


    @Autowired
    StatsMapper statsMapper;

    @Override
    public StatsOverviewVO overview(String range) {
        Long merchantId= BaseContext.getCurrentId();
        LocalDateTime end   = LocalDate.now().plusDays(1).atStartOfDay();    // 半开区间：[start, 明天00:00)
        LocalDateTime start=extracted(range);
        return statsMapper.overview(merchantId,start,end);
    }

    @Override
    public List<StatsTrendItemVO> trend(String range) {
        if ("day".equals(range)) {
            throw new BaseException("趋势图仅支持 week / month");
        }
        Long merchantId = BaseContext.getCurrentId();
        LocalDateTime end = LocalDate.now().plusDays(1).atStartOfDay();
        LocalDateTime start = extracted(range);

        // ① 两条按日结果合并：A=订单数+销售额（orders），B=销量（order_item）
        Map<String, StatsTrendItemVO> map = new HashMap<>();
        for (StatsTrendItemVO a : statsMapper.trendOrders(merchantId, start, end)) {
            map.put(a.getDate(), a);
        }
        for (StatsTrendItemVO b : statsMapper.trendItems(merchantId, start, end)) {
            StatsTrendItemVO item = map.get(b.getDate());
            if (item != null) {
                item.setSoldCount(b.getSoldCount());
            } else {
                b.setOrderCount(0);
                b.setSalesAmount(BigDecimal.ZERO);
                map.put(b.getDate(), b);
            }
        }
        // ② 从 start 到 today 逐天补 0（week=7 条 / month=30 条）
        List<StatsTrendItemVO> result = new ArrayList<>();
        LocalDate d = start.toLocalDate();
        LocalDate today = LocalDate.now();
        while (!d.isAfter(today)) {
            String key = d.toString();
            StatsTrendItemVO item = map.get(key);
            if (item == null) {
                item = StatsTrendItemVO.builder().date(key)
                        .orderCount(0).soldCount(0).salesAmount(BigDecimal.ZERO).build();
            }
            result.add(item);
            d = d.plusDays(1);
        }
        return result;
    }

    @Override
    public List<StatsTopItemVO> top(String range) {
        Long merchantId = BaseContext.getCurrentId();
        LocalDateTime start = extracted(range);
        LocalDateTime end = LocalDate.now().plusDays(1).atStartOfDay();
        return statsMapper.top(merchantId, start, end);
    }

    private static LocalDateTime extracted(String range) {
        LocalDate today = LocalDate.now();
        LocalDate startDate = switch (range) {
            case "day"   -> today;                       // 今日
            case "week"  -> today.minusDays(6);          // 近 7 天
            case "month" -> today.minusDays(29);         // 近 30 天
            default      -> throw new BaseException("range 参数错误（day/week/month）");
        };
        LocalDateTime start = startDate.atStartOfDay();
        return start;

    }
}
