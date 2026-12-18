package com.cloudticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudticket.pojo.entity.UserCoupon;
import com.cloudticket.pojo.vo.UserCouponVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserCouponMapper extends BaseMapper<UserCoupon> {

    /** 我的券包（联表 coupon 取 name；CASE 懒判过期；游标 id 倒序） */
    List<UserCouponVO> selectMyCoupons(@Param("userId") Long userId,
                                       @Param("status") Integer status,
                                       @Param("cursor") Long cursor,
                                       @Param("limit") Integer limit);
}
