package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 我的积分（仅积分余额；签到状态由签到结果 / 签到日历接口提供）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserPointsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 当前积分余额（user.points） */
    private Integer points;
}
