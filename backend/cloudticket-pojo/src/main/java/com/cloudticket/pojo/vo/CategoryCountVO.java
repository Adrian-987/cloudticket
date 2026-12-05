package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 票档维度计数（限购历史统计 / 取消回补按池分组用） */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CategoryCountVO {
    private Long categoryId;

    /** 票来源池：1公开 2会员 */
    private Integer pool;

    private Integer cnt;
}
