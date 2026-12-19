package com.cloudticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cloudticket.pojo.dto.AdminCouponPageQuery;
import com.cloudticket.pojo.entity.Coupon;
import com.cloudticket.pojo.vo.AdminCouponPageVO;
import com.cloudticket.pojo.vo.UserCouponListItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CouponMapper extends BaseMapper<Coupon> {

    /** 领取中心：启用且在有效期内（userId 用于算 received） */
    List<UserCouponListItemVO> listItem(@Param("userId") Long userId);

    Page<AdminCouponPageVO> page(Page<AdminCouponPageVO> page, AdminCouponPageQuery query);

}
