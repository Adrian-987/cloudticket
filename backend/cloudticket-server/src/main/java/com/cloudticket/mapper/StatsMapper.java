package com.cloudticket.mapper;

import com.cloudticket.pojo.vo.StatsOverviewVO;
import com.cloudticket.pojo.vo.StatsTopItemVO;
import com.cloudticket.pojo.vo.StatsTrendItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface StatsMapper {

    StatsOverviewVO overview(@Param("merchantId") Long merchantId,
                             @Param("start") LocalDateTime start,
                             @Param("end") LocalDateTime end);

    List<StatsTrendItemVO> trendOrders(@Param("merchantId") Long merchantId,
                                       @Param("start") LocalDateTime start,
                                       @Param("end") LocalDateTime end);

    List<StatsTrendItemVO> trendItems(@Param("merchantId") Long merchantId,
                                      @Param("start") LocalDateTime start,
                                      @Param("end") LocalDateTime end);

    /** Top10 固定 10 条 */
    List<StatsTopItemVO> top(@Param("merchantId") Long merchantId,
                             @Param("start") LocalDateTime start,
                             @Param("end") LocalDateTime end);
}
