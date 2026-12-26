package com.cloudticket.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 发表演出评论/回复请求参数
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommentCreateDTO {

    /** 评论/回复内容；去首尾空白后 1~500 字，写入前敏感词过滤 */
    private String content;
}
