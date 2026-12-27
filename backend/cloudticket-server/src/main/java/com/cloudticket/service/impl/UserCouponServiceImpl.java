package com.cloudticket.service.impl;

import cn.hutool.core.util.DesensitizedUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cloudticket.common.context.BaseContext;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.common.result.PageResult;
import com.cloudticket.mapper.CouponMapper;
import com.cloudticket.mapper.UserCouponMapper;
import com.cloudticket.pojo.dto.UserCouponPageQuery;
import com.cloudticket.pojo.entity.Coupon;
import com.cloudticket.pojo.entity.UserCoupon;
import com.cloudticket.pojo.enums.CouponStatus;
import com.cloudticket.pojo.enums.UserCouponStatus;
import com.cloudticket.pojo.vo.AdminCouponRecordVO;
import com.cloudticket.pojo.vo.UserCouponVO;
import com.cloudticket.service.UserCouponService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserCouponServiceImpl extends ServiceImpl<UserCouponMapper, UserCoupon> implements UserCouponService {

    @Autowired
    UserCouponMapper userCouponMapper;

    @Autowired
    CouponMapper couponMapper;


    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long userReview(Long couponId) {
        Long userId= BaseContext.getCurrentId();
        Coupon coupon = couponMapper.selectById(couponId);
        if (coupon==null||coupon.getStatus()!= CouponStatus.ENABLED.getCode()){
            throw new BaseException("该券目前不存在");
        }
        if (coupon.getValidStart().isAfter(LocalDateTime.now())||coupon.getValidEnd().isBefore(LocalDateTime.now())){
            throw new BaseException("还不在该券的领取时间");
        }
        if (coupon.getPointsCost() != null && coupon.getPointsCost() > 0) {
            throw new BaseException("该券需积分兑换");
        }

        // 先查重：已领过 → 明确提示（否则 total=1 时会被"已领完"盖掉）
        Long owned = userCouponMapper.selectCount(Wrappers.<UserCoupon>lambdaQuery()
                .eq(UserCoupon::getUserId, userId)
                .eq(UserCoupon::getCouponId, couponId));
        if (owned != null && owned > 0) {
            throw new BaseException("您已领取过该券");
        }
        UserCoupon userCoupon;
        try {
            userCoupon = issueUserCoupon(userId, coupon);
        } catch (DuplicateKeyException e) {
            throw new BaseException("您已领取过该券");     // 唯一键重复：事务回滚，issued 也回滚
        }
        if (userCoupon == null) {
            throw new BaseException("该券已领完");
        }
        return userCoupon.getId();
    }

    //用于扣减卷库和写用户卷
    @Override
    public UserCoupon issueUserCoupon(Long userId, Coupon coupon) {
        Long couponId = coupon.getId();
        // 防超发：CAS issued+1 WHERE issued < total，影响 0 行 = 已领完（返回 null 由调用方翻译文案）
        int rows = couponMapper.update(null, Wrappers.<Coupon>lambdaUpdate()
                .lt(Coupon::getIssued, coupon.getTotal())
                .eq(Coupon::getId, couponId)
                .setIncrBy(Coupon::getIssued, 1));
        if (rows == 0) {
            return null;
        }
        UserCoupon userCoupon = UserCoupon.builder().couponId(couponId)
                .userId(userId)
                .status(UserCouponStatus.UNUSED.getCode())
                .reduceAmount(coupon.getReduceAmount())
                .minAmount(coupon.getMinAmount())
                .expireTime(coupon.getValidEnd())
                .getTime(LocalDateTime.now())
                .build();
        save(userCoupon);
        return userCoupon;
    }

    @Override
    public CursorPageResult<UserCouponVO> mine(UserCouponPageQuery query) {
        Long userId = BaseContext.getCurrentId();
        int status = query.getStatus() == null ? 0 : query.getStatus();          // 文档：默认 0 未使用
        int limit = query.getLimit() == null ? 10 : Math.min(query.getLimit(), 50);

        // 联表查（多取 1 条判断 hasMore）
        List<UserCouponVO> list = userCouponMapper.selectMyCoupons(
                userId, status, query.getCursor(), limit + 1);

        boolean hasMore = list.size() > limit;
        String nextCursor = null;
        if (hasMore) {
            list = list.subList(0, limit);
            nextCursor = String.valueOf(list.getLast().getUserCouponId());
        }
        list.forEach(vo -> vo.setStatusDesc(UserCouponStatus.of(vo.getStatus()).getDesc()));

        return CursorPageResult.<UserCouponVO>builder()
                .rows(list).nextCursor(nextCursor).hasMore(hasMore).build();
    }
}
