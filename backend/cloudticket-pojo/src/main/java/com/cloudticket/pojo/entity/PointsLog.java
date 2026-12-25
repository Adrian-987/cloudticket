package com.cloudticket.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 积分流水（points_log）：只追加、不改不删的不可变账本
 *
 * <p>user.points 为冗余余额，与本表同事务更新；uk_user_biz(user_id, biz_no) 保证幂等。
 * 类型见 PointsLogType：1 签到奖励（+5）、2 积分兑换（-pointsCost）。</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("points_log")
public class PointsLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户 id */
    private Long userId;

    /** 积分变动：正数=获得 负数=消耗 */
    private Integer changeAmount;

    /** 类型：1 签到奖励 2 积分兑换 */
    private Integer type;

    /** 业务幂等号：SIGN:{userId}:{yyyyMMdd} / EXCHANGE:{userCouponId} */
    private String bizNo;

    /** 展示文案快照：每日签到奖励 / 兑换优惠券：券名 */
    private String remark;

    /** 创建时间（DB 默认 CURRENT_TIMESTAMP） */
    private LocalDateTime createTime;
}
