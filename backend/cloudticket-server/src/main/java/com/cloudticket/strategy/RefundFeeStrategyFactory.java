package com.cloudticket.strategy;

import com.cloudticket.common.exception.BaseException;
import com.cloudticket.pojo.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RefundFeeStrategyFactory {

    @Autowired
    List<RefundFeeStrategy> list;

    public RefundFeeStrategy get(User user){
        return list.stream()
                .filter(s -> s.support(user))
                .findFirst()
                .orElseThrow(() -> new BaseException("无匹配的退票手续费策略"));
    }


}
