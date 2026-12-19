package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 管理端·券领取记录项
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminCouponRecordVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long userCouponId;

    private Long userId;

    /** 领取用户手机号（脱敏） */
    private String phone;

    /** 0 未使用 / 1 已使用 / 2 已过期（2 为查询派生，DB 不存） */
    private Integer status;

    private String statusDesc;

    /** 使用的订单号（未使用时为 null） */
    private String orderNo;

    private LocalDateTime getTime;

    /** 使用时间（未使用时为 null） */
    private LocalDateTime useTime;
}
