package com.cloudticket.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cloudticket.common.result.PageResult;
import com.cloudticket.pojo.dto.AdminCouponCreateDTO;
import com.cloudticket.pojo.dto.AdminCouponPageQuery;
import com.cloudticket.pojo.dto.AdminCouponStatusDTO;
import com.cloudticket.pojo.dto.AdminCouponUpdateDTO;
import com.cloudticket.pojo.entity.Coupon;
import com.cloudticket.pojo.vo.AdminCouponPageVO;
import com.cloudticket.pojo.vo.AdminCouponRecordVO;
import com.cloudticket.pojo.dto.AdminCouponRecordPageQuery;
import com.cloudticket.pojo.vo.UserCouponListItemVO;

import java.util.List;
import com.cloudticket.pojo.vo.UserCouponListItemVO;
import jakarta.validation.Valid;

public interface CouponService extends IService<Coupon> {
    List<UserCouponListItemVO> listItem();

    Long couponSave(@Valid AdminCouponCreateDTO adminCouponCreateDTO);

    PageResult<AdminCouponPageVO> pageCoupon(@Valid AdminCouponPageQuery query);

    Boolean updateCoupon(Long id, @Valid AdminCouponUpdateDTO dto);

    Boolean statusCoupon(Long id, @Valid AdminCouponStatusDTO dto);

    Boolean delectCoupon(Long id);

    /** 领取记录（分页） */
    PageResult<AdminCouponRecordVO> records(Long couponId, AdminCouponRecordPageQuery query);
}
