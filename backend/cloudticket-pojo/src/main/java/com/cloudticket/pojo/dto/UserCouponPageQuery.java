package com.cloudticket.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 我的券包查询参数（游标分页）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserCouponPageQuery {

    /** 状态筛选：0 未使用（默认）/ 1 已使用 / 2 已过期 */
    private Integer status;

    /** 游标：上一页最后一条 id（首页不传） */
    private Long cursor;

    /** 每页条数（默认 10，最大 50） */
    private Integer limit;
}
