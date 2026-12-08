package com.cloudticket.service;

import com.cloudticket.pojo.entity.Orders;
import com.cloudticket.pojo.vo.PayCreateVO;

import java.util.Map;

public interface PaymentService {

    PayCreateVO createPay(String orderNo);

    String  handleNotify(Map<String, String> params);
}
