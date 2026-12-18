package com.cloudticket.controller.user;

import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.common.result.PageResult;
import com.cloudticket.common.result.Result;
import com.cloudticket.pojo.dto.UserCouponPageQuery;
import com.cloudticket.pojo.entity.UserCoupon;
import com.cloudticket.pojo.vo.UserCouponListItemVO;
import com.cloudticket.pojo.vo.UserCouponVO;
import com.cloudticket.service.CouponService;
import com.cloudticket.service.UserCouponService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/user")
public class UserCouponController {

    @Autowired
    CouponService couponService;

    @Autowired
    UserCouponService userCouponService;

    @GetMapping("/coupons")
    public Result<List<UserCouponListItemVO>> listItem(){
        List<UserCouponListItemVO> list=couponService.listItem();
        return Result.success(list);
    }

    @PostMapping("/coupons/{couponId}/receive")
    public Result<Long> userReview(@PathVariable Long couponId){
        Long userCouponNo=userCouponService.userReview(couponId);
        return Result.success(userCouponNo);
    }

    @GetMapping("/coupons/mine")
    public Result<CursorPageResult<UserCouponVO>> mine(UserCouponPageQuery userCouponPageQuery){
        CursorPageResult<UserCouponVO> list=userCouponService.mine(userCouponPageQuery);
        return Result.success(list);
    }
}
