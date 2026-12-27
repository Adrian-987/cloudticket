package com.cloudticket.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cloudticket.pojo.entity.PointsLog;
import com.cloudticket.pojo.vo.UserSignCalendarVO;
import com.cloudticket.pojo.vo.UserSignResultVO;

public interface PointService extends IService<PointsLog> {
    UserSignResultVO pointSign();

    UserSignCalendarVO pointCalendar();
}
