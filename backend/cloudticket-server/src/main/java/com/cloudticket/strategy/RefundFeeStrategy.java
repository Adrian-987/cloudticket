package com.cloudticket.strategy;

import com.cloudticket.pojo.entity.User;

import java.math.BigDecimal;

public interface RefundFeeStrategy {

    /** 计算手续费 */
    BigDecimal calculate(BigDecimal payAmount);

    /** 当前用户是否适用此策略 */
    boolean support(User user);
}
