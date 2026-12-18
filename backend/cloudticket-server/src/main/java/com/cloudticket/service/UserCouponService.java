package com.cloudticket.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.pojo.dto.UserCouponPageQuery;
import com.cloudticket.pojo.entity.UserCoupon;
import com.cloudticket.pojo.vo.UserCouponVO;

public interface UserCouponService extends IService<UserCoupon> {
    Long userReview(Long couponId);

    CursorPageResult<UserCouponVO> mine(UserCouponPageQuery userCouponPageQuery);
}
