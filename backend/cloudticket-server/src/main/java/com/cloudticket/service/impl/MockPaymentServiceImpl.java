package com.cloudticket.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudticket.common.context.BaseContext;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.pojo.entity.Orders;
import com.cloudticket.pojo.entity.Refund;
import com.cloudticket.pojo.enums.OrderStatus;
import com.cloudticket.pojo.vo.PayCreateVO;
import com.cloudticket.service.OrderService;
import com.cloudticket.service.PaymentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Service
@Slf4j
@ConditionalOnProperty(name = "ck.pay.provider", havingValue = "mock", matchIfMissing = true)
public class MockPaymentServiceImpl implements PaymentService {


    private static final String FAILURE="failure";
    private static final String SUCCESS="success";

    @Autowired
    OrderService orderService;

    @Override
    public PayCreateVO createPay(String orderNo) {
        Orders order = orderService
                .getOne(Wrappers.lambdaQuery(Orders.class).eq(Orders::getOrderNo,orderNo));        // 查单
        if (order == null || !order.getUserId().equals(BaseContext.getCurrentId())) {
            throw new BaseException("该订单不存在");
        }
        if (order.getStatus() != OrderStatus.WAIT_PAY.getCode()){
            throw new BaseException("该订单状态已变化");
        }
        if (order.getExpireTime().isBefore(LocalDateTime.now())){
            throw new BaseException("该订单已过期");
        }
        return PayCreateVO.builder()
                .provider("mock")
                .paid(true)
                .build();
    }

    @Override
    public String  handleNotify(Map<String, String> params) {
        String orderNo= params.get("out_trade_no");
        Orders order=orderService.getOne(Wrappers.lambdaQuery(Orders.class).eq(Orders::getOrderNo,orderNo));
        if (order==null){
            return FAILURE;
        }
        Map<String, String> notify = Map.of(
                "out_trade_no", orderNo,
                "trade_no", "MOCK_" + orderNo,
                "total_amount", order.getPayAmount().toPlainString());
        orderService.processPaySuccess(orderNo, "MOCK_" + orderNo, order.getPayAmount(), notify);
        return SUCCESS;
    }

    @Override
    public void refund(Orders orders, Refund refund, BigDecimal amount, String reason) {
        log.info("[MOCK] 退款成功 orderNo={} refundNo={} amount={} reason={}",
                orders.getOrderNo(), refund.getRefundNo(), amount, reason);
    }

    @Override
    public boolean tryCloseTrade(String orderNo) {
        return true;
    }
}
