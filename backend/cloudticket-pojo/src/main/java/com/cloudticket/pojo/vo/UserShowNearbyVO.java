package com.cloudticket.pojo.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserShowNearbyVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String title;
    private Integer category;
    private String categoryDesc;
    private String coverUrl;
    private String venueName;
    private String city;
    private BigDecimal minPrice;
    private Integer status;
    private String statusDesc;
    private BigDecimal distanceKm;

    /** 内部用：SQL 查出来用于回填 distanceKm，不返回前端 */
    @JsonIgnore
    private Long venueId;
}