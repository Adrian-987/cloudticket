package com.cloudticket.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 演出评论列表查询参数（游标分页；一级评论与回复列表共用）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserCommentPageQuery {

    /** 游标：上一页最后一条的 id（一级评论列表为 commentId；回复列表为 replyId）；首页不传 */
    private Long cursor;

    /** 每页条数（默认 10，最大 50） */
    private Integer limit;
}
