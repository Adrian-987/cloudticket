package com.cloudticket.controller.admin;

import com.cloudticket.common.result.PageResult;
import com.cloudticket.common.result.Result;
import com.cloudticket.pojo.dto.*;
import com.cloudticket.pojo.vo.AdminCouponDetailVO;
import com.cloudticket.pojo.vo.AdminCouponPageVO;
import com.cloudticket.pojo.vo.AdminCouponRecordVO;
import com.cloudticket.service.CouponService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin")
public class AdminCouponController {

    @Autowired
    CouponService couponService;

    @PostMapping("/coupons")
    public Result<Long> couponSave(@RequestBody @Valid AdminCouponSaveDTO dto) {
        return Result.success(couponService.couponSave(dto));
    }

    @GetMapping("/coupons/{id}")
    public Result<AdminCouponDetailVO> couponDetail(@PathVariable Long id) {
        return Result.success(couponService.couponDetail(id));
    }

    @GetMapping("/coupons/page")
    public Result<PageResult<AdminCouponPageVO>> pageCoupon(AdminCouponPageQuery query){
        PageResult<AdminCouponPageVO> pageResult=couponService.pageCoupon(query);
        return Result.success(pageResult);
    }

    @PutMapping("/coupons/{id}")
    public Result<Void> updateCoupon(@PathVariable Long id, @RequestBody @Valid AdminCouponSaveDTO dto){
        couponService.updateCoupon(id,dto);
        return Result.success();
    }

    @PutMapping("/coupons/{id}/status")
    public Result<Void> statusCoupon(@PathVariable Long id, @RequestBody @Valid AdminCouponStatusDTO dto){
        couponService.statusCoupon(id,dto);
        return Result.success();
    }

    @DeleteMapping("/coupons/{id}")
    public Result<Void> delectCoupon(@PathVariable Long id){
        couponService.delectCoupon(id);
        return Result.success();
    }

    @GetMapping("/coupons/{id}/records")
    public Result<PageResult<AdminCouponRecordVO>> records(@PathVariable Long id,
                                                           AdminCouponRecordPageQuery query){
        return Result.success(couponService.records(id, query));
    }
}
