package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 每日签到结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSignResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 本次获得积分（固定 5） */
    private Integer pointsAwarded;

    /** 今日是否已签到（成功固定 true） */
    private Boolean todaySigned;

    /** 本月累计签到天数 */
    private Integer monthSignedCount;
}
