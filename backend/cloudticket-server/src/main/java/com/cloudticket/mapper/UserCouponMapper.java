package com.cloudticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cloudticket.pojo.dto.AdminCouponRecordPageQuery;
import com.cloudticket.pojo.vo.AdminCouponRecordVO;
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

    /** 管理端·某券模板的领取记录（联表 user 取 phone；CASE 派生过期；LEFT JOIN orders 取 orderNo） */
    IPage<AdminCouponRecordVO> selectCouponRecords(Page<AdminCouponRecordVO> page,
                                                   @Param("couponId") Long couponId,
                                                   @Param("q") AdminCouponRecordPageQuery q);

    int updateUse(@Param("orderId") Long orderId,
                  @Param("userCouponId") Long userCouponId);

    void release(@Param("orderId") Long orderId,
                 @Param("userId") Long userId);
}
