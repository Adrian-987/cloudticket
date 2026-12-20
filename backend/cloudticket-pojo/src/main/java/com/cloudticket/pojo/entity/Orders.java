package com.cloudticket.pojo.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单表（orders）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("orders")
public class Orders implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;

    private Long userId;

    private Long merchantId;

    private Long showId;

    private Long sessionId;

    private Integer orderType;

    /** 会员档位快照（MONTH/YEAR，仅 orderType=2 会员订单有值） */
    private String vipPlanCode;

    /** 会员池扣减数（整单汇总；会员跨池时 >0） */
    private Integer memberQty;

    /** 公开池扣减数（整单汇总） */
    private Integer realQty;

    private BigDecimal amount;

    private BigDecimal discountAmount;

    private BigDecimal payAmount;

    private Long couponId;

    private Integer status;

    private LocalDateTime expireTime;

    private LocalDateTime payTime;

    private String outTradeNo;

    private String cancelReason;

    private Long userCouponId;


    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT)
    private Long createUser;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateUser;
}
