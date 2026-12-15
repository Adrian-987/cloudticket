package com.cloudticket.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户端退票记录查询参数（游标分页）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserRefundPageQuery {

    /** 状态筛选：0 待审核 / 1 退款中 / 2 已退款 / 3 已拒绝 / 4 退款失败 */
    private Integer status;

    /** 游标：上一页最后一条 id（首页不传） */
    private Long cursor;

    /** 每页条数（默认 10，上限 50） */
    private Integer limit = 10;
}
