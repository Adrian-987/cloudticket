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
 * 社区帖子点赞关系（post_like）
 *
 * <p>uk_post_user(post_id, user_id) 为防重复点赞的最终依据；
 * Redis Set / ZSet 仅作判重快路径与热榜排序，可由本表重建。</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("post_like")
public class PostLike implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 帖子 id */
    private Long postId;

    /** 点赞用户 id */
    private Long userId;

    /** 点赞时间（DB 默认 CURRENT_TIMESTAMP） */
    private LocalDateTime createTime;
}
