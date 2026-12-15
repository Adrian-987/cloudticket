package com.cloudticket.strategy;

import com.cloudticket.pojo.entity.User;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class NormalRefundFeeStrategy implements RefundFeeStrategy{

    private static final BigDecimal RATE = new BigDecimal("0.05");


    @Override
    public BigDecimal calculate(BigDecimal payAmount) {
        // ★ 必须 setScale(2, HALF_UP)：否则 380×0.05 可能得到 19.0 或 18.999...9
        return payAmount.multiply(RATE).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public boolean support(User user) {

        return user == null || user.getVipLevel() == null || user.getVipLevel()== 0;
    }
}
