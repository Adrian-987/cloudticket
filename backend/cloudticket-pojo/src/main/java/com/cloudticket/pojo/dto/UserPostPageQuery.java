package com.cloudticket.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 社区帖子列表查询参数（游标分页，广场 / 我的帖子共用）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserPostPageQuery {

    /** 游标：上一页最后一条帖子的 postId（首页不传） */
    private Long cursor;

    /** 每页条数（默认 10，最大 50） */
    private Integer limit;
}
