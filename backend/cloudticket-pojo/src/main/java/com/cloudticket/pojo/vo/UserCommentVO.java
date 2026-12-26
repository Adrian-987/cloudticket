package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 演出评论区一级评论列表项（含回复数与最新 2 条回复预览）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserCommentVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 一级评论 id */
    private Long commentId;

    /** 评论作者用户 id */
    private Long userId;

    /** 评论作者昵称 */
    private String nickname;

    /** 评论作者头像地址（可为 null） */
    private String avatarUrl;

    /** 评论内容（已过滤敏感词） */
    private String content;

    /** 该一级评论下的回复数 */
    private Integer replyCount;

    /** 评论时间 */
    private LocalDateTime createTime;

    /** 最新 2 条回复预览（按时间倒序；无回复为空数组） */
    private List<UserCommentReplyVO> replies;
}
