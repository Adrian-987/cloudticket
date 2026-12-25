package com.cloudticket.pojo.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("coupon")
public class Coupon implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private Integer type=1;            // 1 满减（仅此一种）
    private BigDecimal minAmount;    // 门槛
    private BigDecimal reduceAmount; // 减多少
    private LocalDateTime validStart;
    private LocalDateTime validEnd;
    private Integer total;           // 总量
    private Integer issued=0;          // 已领
    private Integer status=0;          // 0 停用 / 1 启用
    private Integer pointsCost=0;      // 积分兑换价：0 普通领取券 / >0 仅积分兑换券（所需积分）
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT)
    private Long createUser;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateUser;
}
