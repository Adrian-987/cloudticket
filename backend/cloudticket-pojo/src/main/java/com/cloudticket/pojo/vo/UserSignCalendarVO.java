package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 本月签到日历（仅当前自然月）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSignCalendarVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 当前年月，格式 yyyy-MM（如 2026-12） */
    private String yearMonth;

    /** 本月已签到日期（当月第几天，升序；未签到为空数组） */
    private List<Integer> signedDays;

    /** 本月累计签到天数 */
    private Integer monthSignedCount;

    /** 今日是否已签到 */
    private Boolean todaySigned;
}
