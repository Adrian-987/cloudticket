package com.cloudticket.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.pojo.dto.UserCouponPageQuery;
import com.cloudticket.pojo.entity.Coupon;
import com.cloudticket.pojo.entity.UserCoupon;
import com.cloudticket.pojo.vo.UserCouponVO;

public interface UserCouponService extends IService<UserCoupon> {
    Long userReview(Long couponId);

    CursorPageResult<UserCouponVO> mine(UserCouponPageQuery userCouponPageQuery);

    /**
     * 公共发券：CAS 占发行额度（issued + 1，上限 total）并写入用户券快照。
     *
     * <p>领取与积分兑换共用；事务由调用方入口方法（userReview / 积分兑换）控制，
     * 抛出的 BaseException（RuntimeException）会触发调用方事务回滚。
     * 调用方需自行先查重；失败直接以业务异常抛出：额度已用完 → "该券已领完"，
     * 唯一键冲突 → "您已领取过该券"。</p>
     *
     * @param userId 用户 id
     * @param coupon 券模板（已校验存在/启用/在有效期内）
     * @return 发券成功返回用户券
     */
    UserCoupon issueUserCoupon(Long userId, Coupon coupon);
}
