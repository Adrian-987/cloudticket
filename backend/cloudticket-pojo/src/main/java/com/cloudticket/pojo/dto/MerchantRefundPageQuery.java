package com.cloudticket.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 主办方端退票列表查询参数（游标分页）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MerchantRefundPageQuery {

    /** 状态筛选：0 待审核 / 1 退款中 / 2 已退款 / 3 已拒绝 / 4 退款失败 */
    private Integer status;

    /** 演出筛选 */
    private Long showId;

    /** 是否会员筛选：0 普通 / 1 会员（不传为全部） */
    private Integer isVip;

    /** 游标：上一页最后一条 id（首页不传） */
    private Long cursor;

    /** 每页条数（默认 10，上限 50） */
    private Integer limit = 10;
}
