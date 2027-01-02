package com.cloudticket.controller.user;

import com.cloudticket.common.exception.BaseException;
import com.cloudticket.common.result.Result;
import com.cloudticket.service.PaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/user")
@ConditionalOnProperty(name = "ck.pay.provider", havingValue = "mock")
public class UserMockPayController {

    @Autowired
    PaymentService paymentService;

    @PostMapping("/pay/mock/{orderNo}")
    public Result orderPay(@PathVariable String orderNo) {

        String result = paymentService.handleNotify(
                Map.of("out_trade_no", orderNo));

        if (!"success".equals(result)) {
            throw new BaseException("模拟支付失败");
        }

        return Result.success();
    }
}