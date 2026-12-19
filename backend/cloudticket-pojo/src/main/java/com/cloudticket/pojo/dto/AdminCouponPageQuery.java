package com.cloudticket.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 管理端·券模板分页查询参数
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminCouponPageQuery {

    /** 券名称模糊查询 */
    private String name;

    /** 0 停用 / 1 启用 */
    private Integer status;

    /** 页码，默认 1 */
    private Integer pageNum = 1;

    /** 每页条数，默认 10，最大 100 */
    private Integer pageSize = 10;
}
