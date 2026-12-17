package com.cloudticket.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("user_coupon")
public class UserCoupon implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long couponId;
    private Long userId;
    private Integer status;          // 0 未使用 / 1 已使用 / 2 已过期
    private Long orderId;            // 已用后指向订单
    private BigDecimal reduceAmount; // 快照（防模板改价）
    private BigDecimal minAmount;    // 快照
    private LocalDateTime expireTime;
    private LocalDateTime getTime;   // DB DEFAULT CURRENT_TIMESTAMP
    private LocalDateTime useTime;   // 可用时写
}
