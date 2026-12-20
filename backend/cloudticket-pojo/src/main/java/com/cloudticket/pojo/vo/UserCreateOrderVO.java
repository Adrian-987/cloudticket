package com.cloudticket.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserCreateOrderVO {
    private String orderNo;

    /** 订单 id（P3 异步处理中为 null，落库后轮询详情才有） */
    private Long orderId;

    private BigDecimal payAmount;

    private LocalDateTime expireTime;

    /** 处理状态：0 处理中（排队） */
    private Integer status;

    /** 处理中 */
    private String statusDesc;

    /** 提示文案（如：订单已提交，正在为您锁定票位，请稍候） */
    private String tip;

    private BigDecimal discountAmount;
}
