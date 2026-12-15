package com.cloudticket.strategy;

import com.cloudticket.pojo.entity.User;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Component
public class VipRefundFeeStrategy implements RefundFeeStrategy{
    @Override
    public BigDecimal calculate(BigDecimal payAmount) {
        return BigDecimal.ZERO;
    }

    @Override
    public boolean support(User user) {
        return user != null &&user.getVipLevel()!=null&& user.getVipLevel()==1&& user.getVipExpireTime().isAfter(LocalDateTime.now());
    }
}
