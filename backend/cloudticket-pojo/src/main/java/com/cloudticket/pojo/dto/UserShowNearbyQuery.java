package com.cloudticket.pojo.dto;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserShowNearbyQuery {
    private BigDecimal lng;        // 经度 -180~180
    private BigDecimal lat;        // 纬度 -90~90
    private BigDecimal radiusKm;   // 半径（公里），默认 20，1~100
    private Integer category;      // 分类 code，可选
    private String sort;           // distance（默认）| sales
    private Integer pageNum = 1;
    private Integer pageSize = 10;
}
