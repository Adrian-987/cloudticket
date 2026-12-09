package com.cloudticket.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudticket.common.context.BaseContext;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.config.AlipayProperties;
import com.cloudticket.pojo.entity.Orders;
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

@Slf4j
@Service
@ConditionalOnProperty(name = "ck.pay.provider", havingValue = "alipay")
public class alipayPaymentServiceImpl implements PaymentService {

    private static final String FAILURE="failure";
    private static final String SUCCESS="success";
    private static final String TRADE_STATUS_SUCCESS="TRADE_SUCCESS";
    private static final String TRADE_STATUS_FINISHED="TRADE_FINISHED";

    @Autowired
    OrderService orderService;

    @Autowired
    AlipayClient alipayClient;

    @Autowired
    AlipayProperties alipayProperties;

    @Override
    public PayCreateVO createPay(String orderNo) {
        // ① 校验（与 mock 相同：归属/待支付/未过期）
        Orders order = orderService.getOne(Wrappers.lambdaQuery(Orders.class)
                .eq(Orders::getOrderNo, orderNo));
        if (order == null || !order.getUserId().equals(BaseContext.getCurrentId())) {
            throw new BaseException("该订单不存在");
        }
        if (order.getStatus() != OrderStatus.WAIT_PAY.getCode()) {
            throw new BaseException("该订单状态已变化");
        }
        if (order.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new BaseException("该订单已过期");
        }

        // ② 构造支付宝请求
        AlipayTradePagePayRequest req = new AlipayTradePagePayRequest();
        req.setNotifyUrl(alipayProperties.getNotifyUrl());      // 支付宝回调（必须公网）
        req.setReturnUrl(alipayProperties.getReturnUrl());      // 浏览器跳回（可 localhost）

        JSONObject biz = new JSONObject();
        biz.put("out_trade_no", orderNo);                          // 你的订单号
        biz.put("total_amount", order.getPayAmount().toPlainString()); // 元，两位小数
        biz.put("subject", "演出票-" + orderNo);
        biz.put("product_code", "FAST_INSTANT_TRADE_PAY");         // 网页支付固定值
        req.setBizContent(biz.toJSONString());

        try {
            String body = alipayClient.pageExecute(req).getBody();
            return PayCreateVO.builder()
                    .provider("alipay")
                    .payForm(body)
                    .paid(false)
                    .build();
        }catch (Exception e){
            log.error("生成支付表单失败,订单号为:{}",orderNo);
            throw new BaseException("生成支付表单失败");
        }
    }

    @Override
    public String handleNotify(Map<String, String> params) {
        try {
            boolean success= AlipaySignature.rsaCheckV1(params,alipayProperties.getAlipayPublicKey(),"UTF-8","RSA2");
            if (!success){
                log.error("支付宝回调验签失败,param:{}",params);
                return FAILURE;
            }
            if (!alipayProperties.getAppId().equals(params.get("app_id"))){
                log.error("回调 app_id 不匹配: {}", params.get("app_id"));
                return FAILURE;
            }
            String status=params.get("trade_status");
            if (!TRADE_STATUS_SUCCESS.equals(status)&&!TRADE_STATUS_FINISHED.equals(status)){
                log.error("非支付成功状态,忽略, orderNo={} tradeStatus={}",params.get("out_trade_no"), status);
                return SUCCESS;
            }
            orderService.processPaySuccess(params.get("out_trade_no"),
                    params.get("trade_no"),
                    new BigDecimal(params.get("total_amount")),
                    params);
            return SUCCESS;
        } catch (AlipayApiException e) {
            log.error("支付宝回调处理异常",e);
            return FAILURE;
        }
    }
}
