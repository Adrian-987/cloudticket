package com.cloudticket.controller.user;

import com.cloudticket.common.result.Result;
import com.cloudticket.pojo.vo.PayCreateVO;
import com.cloudticket.service.PaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.awt.*;
import java.util.Map;

@RestController
@RequestMapping("/user")
public class UserPayController {

    @Autowired
    PaymentService paymentService;

    @PostMapping("/pay/{orderNo}")
    public Result<PayCreateVO> userPay(@PathVariable String orderNo){
        PayCreateVO payCreateVO=paymentService.createPay(orderNo);
        return Result.success(payCreateVO);
    }

    @PostMapping(value = "/pay/notify",produces = MediaType.TEXT_PLAIN_VALUE)
    public String notify(@RequestParam Map<String ,String >params){
        return paymentService.handleNotify(params);
    }
}
