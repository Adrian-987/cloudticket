package com.cloudticket.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 管理端·券领取记录分页查询参数
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminCouponRecordPageQuery {

    /** 0 未使用 / 1 已使用 / 2 已过期（2 为查询派生：DB status=0 且 expire_time<=now） */
    private Integer status;

    /** 页码，默认 1 */
    private Integer pageNum = 1;

    /** 每页条数，默认 10，最大 100 */
    private Integer pageSize = 10;
}
