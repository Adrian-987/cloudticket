package com.cloudticket.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cloudticket.mapper.CouponMapper;
import com.cloudticket.pojo.entity.Coupon;
import com.cloudticket.service.CouponService;
import org.springframework.stereotype.Service;

@Service
public class CouponServiceImpl extends ServiceImpl<CouponMapper, Coupon>implements CouponService {
}
