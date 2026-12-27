package com.cloudticket.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.pojo.dto.UserPointsLogPageQuery;
import com.cloudticket.pojo.entity.PointsLog;
import com.cloudticket.pojo.vo.*;

import java.util.List;

public interface PointService extends IService<PointsLog> {
    UserSignResultVO pointSign();

    UserSignCalendarVO pointCalendar();

    UserPointsVO pointInfo();

    CursorPageResult<PointsLogVO> pointLogs(UserPointsLogPageQuery query);

    List<UserPointsCouponVO> pointCoupons();

    Long pointExchange(Long couponId);
}
