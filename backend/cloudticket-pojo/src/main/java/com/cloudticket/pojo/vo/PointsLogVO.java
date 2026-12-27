package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 积分流水列表项（points_log）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PointsLogVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 流水 id */
    private Long logId;

    /** 积分变动值：正数=获得，负数=消耗 */
    private Integer changeAmount;

    /** 类型：1 签到奖励 / 2 积分兑换 */
    private Integer type;

    /** 类型描述：签到奖励 / 积分兑换（与 type 成对返回） */
    private String typeDesc;

    /** 展示文案快照 */
    private String remark;

    /** 变动时间 */
    private LocalDateTime createTime;
}
