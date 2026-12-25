package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 社区帖子列表项（帖子广场 / 我的帖子）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserPostVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 帖子 id */
    private Long postId;

    /** 作者用户 id */
    private Long userId;

    /** 作者昵称 */
    private String nickname;

    /** 作者头像地址（可为 null） */
    private String avatarUrl;

    /** 标题 */
    private String title;

    /** 内容摘要（content 前 100 字） */
    private String summary;

    /** 点赞数 */
    private Integer likeCount;

    /** 当前登录用户是否已点赞 */
    private Boolean liked;

    /** 发布时间 */
    private LocalDateTime createTime;
}
