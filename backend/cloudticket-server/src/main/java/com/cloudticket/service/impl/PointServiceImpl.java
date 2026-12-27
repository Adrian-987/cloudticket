package com.cloudticket.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cloudticket.common.constant.CacheKey;
import com.cloudticket.common.context.BaseContext;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.mapper.PointMapper;
import com.cloudticket.mapper.UserMapper;
import com.cloudticket.pojo.dto.UserPointsLogPageQuery;
import com.cloudticket.pojo.entity.Coupon;
import com.cloudticket.pojo.entity.PointsLog;
import com.cloudticket.pojo.entity.User;
import com.cloudticket.pojo.entity.UserCoupon;
import com.cloudticket.pojo.enums.CouponStatus;
import com.cloudticket.pojo.enums.PointsLogType;
import com.cloudticket.pojo.vo.*;
import com.cloudticket.service.CouponService;
import com.cloudticket.service.PointService;
import com.cloudticket.service.UserCouponService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.dao.DuplicateKeyException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class PointServiceImpl extends ServiceImpl<PointMapper, PointsLog>implements PointService {

    private static final String POINTSLOG_REMARK="每日签到奖励";

    @Autowired
    StringRedisTemplate stringRedisTemplate;

    @Autowired
    UserMapper userMapper;

    @Autowired
    PointMapper pointMapper;

    @Autowired
    CouponService couponService;

    @Autowired
    UserCouponService userCouponService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserSignResultVO pointSign() {
        Long userId = BaseContext.getCurrentId();
        LocalDate today = LocalDate.now();
        String yyyyMM = today.format(DateTimeFormatter.ofPattern("yyyyMM"));   // 202612
        String yyyyMMdd = today.format(DateTimeFormatter.BASIC_ISO_DATE);       // 20261226
        String key = CacheKey.SIGN + userId + ":" + yyyyMM;
        long offset = today.getDayOfMonth() - 1L;// 26 日 → bit 25

        if (Boolean.TRUE.equals(stringRedisTemplate.opsForValue().getBit(key,offset))){
            throw new BaseException("今日已签到");
        }

        String bizNo = "SIGN:" + userId + ":" + yyyyMMdd;
        PointsLog pointsLog=PointsLog.builder()
                .userId(userId)
                .changeAmount(5)
                .type(PointsLogType.SIGN.getCode())
                .bizNo(bizNo)
                .remark(POINTSLOG_REMARK)
                .build();
        try {
            save(pointsLog);
        }catch (DuplicateKeyException e){
            markSigned(key, offset);                    // 自愈位图：DB 已有今天流水
            throw new BaseException("今日已签到");
        }

        int success=userMapper.update(Wrappers.<User>lambdaUpdate()
                .eq(User::getId,userId)
                .setSql("points = points + 5"));
        if (success<=0){
            throw new BaseException("积分获得失败");
        }
        long monthSignedCount = pointMapper.selectCount(
                Wrappers.<PointsLog>lambdaQuery()
                        .eq(PointsLog::getUserId, userId)
                        .eq(PointsLog::getType, PointsLogType.SIGN.getCode())
                        .likeRight(PointsLog::getBizNo, "SIGN:" + userId + ":" + yyyyMM));
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                markSigned(key,offset);
            }
        });
        return UserSignResultVO.builder()
                .pointsAwarded(5)
                .todaySigned(true)
                .monthSignedCount((int)monthSignedCount)
                .build();
    }

    @Override
    public UserSignCalendarVO pointCalendar() {
        Long userId = BaseContext.getCurrentId();
        LocalDate today = LocalDate.now();
        YearMonth ym = YearMonth.from(today);
        String key = CacheKey.SIGN + userId + ":" + ym.format(DateTimeFormatter.ofPattern("yyyyMM"));
        int days = ym.lengthOfMonth();                               // 28~31
        List<Integer> signedDays = new ArrayList<>();
        for (int i=1;i<=days;i++){
            if (Boolean.TRUE.equals(stringRedisTemplate.opsForValue().getBit(key,i-1L))){
                signedDays.add(i);
            }
        }
        return UserSignCalendarVO.builder()
                .yearMonth(ym.toString())
                .signedDays(signedDays)
                .monthSignedCount(signedDays.size())
                .todaySigned(signedDays.contains(today.getDayOfMonth()))
                .build();
    }

    @Override
    public UserPointsVO pointInfo() {
        Long userId = BaseContext.getCurrentId();
        User user = userMapper.selectById(userId);
        int points = (user == null || user.getPoints() == null) ? 0 : user.getPoints();
        return UserPointsVO.builder().points(points).build();
    }

    @Override
    public CursorPageResult<PointsLogVO> pointLogs(UserPointsLogPageQuery query) {
        Long userId = BaseContext.getCurrentId();
        int limit = query.getLimit() == null ? 10 : Math.clamp(query.getLimit(), 1, 50);
        List<PointsLog> logs = pointMapper.selectList(Wrappers.<PointsLog>lambdaQuery()
                .eq(PointsLog::getUserId, userId)
                .lt(query.getCursor() != null, PointsLog::getId, query.getCursor())
                .orderByDesc(PointsLog::getId)
                .last("LIMIT " + (limit + 1)));
        Boolean hasMore = logs.size() > limit;
        List<PointsLogVO> rows = new ArrayList<>();
        String nextCursor = null;
        if (hasMore) {
            logs = logs.subList(0, limit);
            nextCursor = logs.get(limit - 1).getId().toString();
        }
        for (PointsLog log : logs) {
            PointsLogType type = PointsLogType.of(log.getType());
            PointsLogVO pointsLogVO=new PointsLogVO();
            BeanUtils.copyProperties(log,pointsLogVO);
            pointsLogVO.setLogId(log.getId());
            pointsLogVO.setTypeDesc(type.getDesc());
            rows.add(pointsLogVO);
        }
        return new CursorPageResult<>(rows, nextCursor, hasMore);
    }

    @Override
    public List<UserPointsCouponVO> pointCoupons() {
        return pointMapper.pointCoupons(BaseContext.getCurrentId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long pointExchange(Long couponId) {
        Long userId=BaseContext.getCurrentId();
        Coupon coupon = couponService.getById(couponId);
        if (coupon==null){
            throw new BaseException("该优惠券不存在");
        }else if (coupon.getPointsCost()==null||coupon.getPointsCost()<=0){
            throw new BaseException("该券不支持积分兑换");
        } else if (coupon.getStatus() != CouponStatus.ENABLED.getCode() || coupon.getValidStart().isAfter(LocalDateTime.now()) || coupon.getValidEnd().isBefore(LocalDateTime.now())) {
            throw new BaseException("该券当前不可兑换");
        }
        UserCoupon userCoupon = userCouponService.getOne(Wrappers.lambdaQuery(UserCoupon.class)
                .eq(UserCoupon::getCouponId, couponId)
                .eq(UserCoupon::getUserId, userId));
        if (userCoupon!=null){
            throw new BaseException("您已兑换过该券");
        }
        //扣减用户积分
        int row = userMapper.update(Wrappers.<User>lambdaUpdate().eq(User::getId, userId)
                .ge(User::getPoints, coupon.getPointsCost())
                .setSql("points = points - " + coupon.getPointsCost()));
        if (row==0){
            throw new BaseException("该账户积分不足");
        }
        //扣减卷库和写用户卷
        //有异常会自己抛出
        UserCoupon userCoupon1=userCouponService.issueUserCoupon(userId,coupon);
        String bizNo="EXCHANGE:" + userCoupon1.getId();
        String remark="兑换优惠券：" + coupon.getName();
        //写积分流水
        PointsLog pointsLog=PointsLog.builder()
                .userId(userId)
                .changeAmount(-coupon.getPointsCost())
                .type(PointsLogType.EXCHANGE.getCode())
                .bizNo(bizNo)
                .remark(remark)
                .build();
        save(pointsLog);
        return userCoupon1.getId();
    }

    //写入bitmap的当日offset签到记录并刷新时间
    private void markSigned(String key, long offset) {
        try {
            stringRedisTemplate.opsForValue().setBit(key,offset,true);
            LocalDateTime nextMonthStart= YearMonth.now().plusMonths(1).atDay(1).atStartOfDay();
            Long ttl=Math.max(1, Duration.between(LocalDateTime.now(),nextMonthStart).getSeconds());
            stringRedisTemplate.expire(key, ttl, TimeUnit.SECONDS);
        }catch (Exception e){
            log.warn("签到写入 Bitmap 失败 key={} offset={}", key, offset, e);
        }
    }
}
