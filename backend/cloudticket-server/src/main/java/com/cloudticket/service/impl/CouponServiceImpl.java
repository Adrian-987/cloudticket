package com.cloudticket.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cloudticket.common.context.BaseContext;
import com.cloudticket.mapper.CouponMapper;
import com.cloudticket.mapper.UserCouponMapper;
import com.cloudticket.pojo.entity.Coupon;
import com.cloudticket.pojo.vo.UserCouponListItemVO;

import java.util.List;
import com.cloudticket.service.CouponService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class CouponServiceImpl extends ServiceImpl<CouponMapper, Coupon>implements CouponService {

    @Autowired
    UserCouponMapper userCouponMapper;

    @Autowired
    CouponMapper couponMapper;


    @Override
    public List<UserCouponListItemVO> listItem() {
        Long userId= BaseContext.getCurrentId();
        return couponMapper.listItem(userId);
    }
}
