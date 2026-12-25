package com.cloudticket.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 社区帖子（post）
 *
 * <p>字段仅标题与内容（写时经敏感词过滤）；is_deleted 逻辑删除。
 * 点赞真值以 post_like 唯一键为准，like_count 为展示冗余计数。</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("post")
public class Post implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 作者用户 id */
    private Long userId;

    /** 标题（敏感词过滤后） */
    private String title;

    /** 内容（敏感词过滤后） */
    private String content;

    /** 点赞数（冗余计数，展示用） */
    private Integer likeCount;

    /** 逻辑删除：0 正常 1 已删除 */
    private Integer isDeleted;

    /** 创建时间（DB 默认 CURRENT_TIMESTAMP） */
    private LocalDateTime createTime;

    /** 更新时间（DB ON UPDATE CURRENT_TIMESTAMP） */
    private LocalDateTime updateTime;
}
