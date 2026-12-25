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
 * 演出评论（comment）
 *
 * <p>二级扁平结构：一级评论 rootId = 0；回复 rootId = 所属一级评论 id（不能回复回复）。
 * replyCount 仅一级评论维护；回复冗余存所属一级评论的 showId。</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("comment")
public class Comment implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 演出 id（回复冗余存所属一级评论的 show_id） */
    private Long showId;

    /** 作者用户 id */
    private Long userId;

    /** 0 = 一级评论；>0 = 所属一级评论 id */
    private Long rootId;

    /** 内容（敏感词过滤后） */
    private String content;

    /** 回复数（仅一级评论使用） */
    private Integer replyCount;

    /** 逻辑删除：0 正常 1 已删除 */
    private Integer isDeleted;

    /** 创建时间（DB 默认 CURRENT_TIMESTAMP） */
    private LocalDateTime createTime;
}
