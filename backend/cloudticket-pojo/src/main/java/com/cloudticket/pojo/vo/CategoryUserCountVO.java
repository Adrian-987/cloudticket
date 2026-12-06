package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 票档+用户维度计数（装载历史限购用：某场次某票档某用户已购数） */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CategoryUserCountVO {

    private Long categoryId;

    private Long userId;

    private Integer cnt;
}
