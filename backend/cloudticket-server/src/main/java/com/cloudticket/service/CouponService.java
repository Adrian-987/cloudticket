package com.cloudticket.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cloudticket.pojo.entity.Coupon;
import com.cloudticket.pojo.vo.UserCouponListItemVO;

import java.util.List;
import com.cloudticket.pojo.vo.UserCouponListItemVO;

public interface CouponService extends IService<Coupon> {
    List<UserCouponListItemVO> listItem();
}
