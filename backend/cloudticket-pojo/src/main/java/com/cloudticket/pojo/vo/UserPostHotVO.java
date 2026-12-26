package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserPostHotVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Integer rank;
    private Long postId;
    private String title;
    private String nickname;
    private String avatarUrl;
    private Integer likeCount;
}
