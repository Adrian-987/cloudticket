package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 演出评论区回复（一级评论下的扁平回复；也用于一级评论列表中的回复预览）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserCommentReplyVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 回复 id */
    private Long replyId;

    /** 回复作者用户 id */
    private Long userId;

    /** 回复作者昵称 */
    private String nickname;

    /** 回复作者头像地址（可为 null） */
    private String avatarUrl;

    /** 回复内容（已过滤敏感词） */
    private String content;

    /** 回复时间 */
    private LocalDateTime createTime;
}
