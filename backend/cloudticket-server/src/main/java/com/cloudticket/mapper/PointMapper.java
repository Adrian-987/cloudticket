package com.cloudticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudticket.pojo.entity.PointsLog;
import com.cloudticket.pojo.vo.UserPointsCouponVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PointMapper extends BaseMapper<PointsLog> {
    List<UserPointsCouponVO> pointCoupons(@Param("userId") Long userId);
}
