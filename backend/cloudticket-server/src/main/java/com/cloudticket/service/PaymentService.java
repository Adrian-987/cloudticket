package com.cloudticket.service;

import com.cloudticket.pojo.entity.Orders;
import com.cloudticket.pojo.entity.Refund;
import com.cloudticket.pojo.vo.PayCreateVO;

import java.math.BigDecimal;
import java.util.Map;

public interface PaymentService {

    PayCreateVO createPay(String orderNo);

    String handleNotify(Map<String, String> params);

    /**
     * 原路退款。
     * 参数就是支付宝退款 API 的 4 个必填项，不多不少。
     */
    void refund(Orders orders, Refund refund, BigDecimal amount, String reason);

    boolean tryCloseTrade(String orderNo);
}
