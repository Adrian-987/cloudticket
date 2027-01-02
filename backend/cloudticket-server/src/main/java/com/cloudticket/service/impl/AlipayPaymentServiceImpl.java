package com.cloudticket.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.*;
import com.alipay.api.response.AlipayTradeCloseResponse;
import com.alipay.api.response.AlipayTradeQueryResponse;
import com.alipay.api.response.AlipayTradeRefundResponse;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.cloudticket.common.context.BaseContext;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.config.AlipayProperties;
import com.cloudticket.pojo.entity.Orders;
import com.cloudticket.pojo.entity.Refund;
import com.cloudticket.pojo.enums.OrderStatus;
import com.cloudticket.pojo.enums.RefundStatus;
import com.cloudticket.pojo.vo.PayCreateVO;
import com.cloudticket.service.OrderService;
import com.cloudticket.service.PaymentService;
import com.cloudticket.service.RefundService;
import lombok.extern.slf4j.Slf4j;
import org.checkerframework.checker.units.qual.A;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Slf4j
@Service
@ConditionalOnProperty(name = "ck.pay.provider", havingValue = "alipay")
public class AlipayPaymentServiceImpl implements PaymentService {

    private static final String FAILURE="failure";
    private static final String SUCCESS="success";
    private static final String TRADE_STATUS_SUCCESS="TRADE_SUCCESS";
    private static final String TRADE_STATUS_FINISHED="TRADE_FINISHED";
    private static final String TRADE_NOT_EXIST = "ACQ.TRADE_NOT_EXIST";
    private static final String TRADE_WAIT = "WAIT_BUYER_PAY";
    private static final String TRADE_CLOSED = "TRADE_CLOSED";
    private static final String REFUND_CODE="10000";
    private static final String SUCCESS_CODE = "10000";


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
        if (!order.getExpireTime().isAfter(LocalDateTime.now())) {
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
        biz.put("time_expire", order.getExpireTime()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));   //支付截止时间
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

    @Override
    public void refund(Orders orders, Refund refund, BigDecimal amount, String reason) {

        String orderNo = orders.getOrderNo();
        String refundNo = refund.getRefundNo();

        AlipayTradeRefundRequest request=new AlipayTradeRefundRequest();
        JSONObject biz=new JSONObject();

        biz.put("out_trade_no", orderNo);                    // 原支付订单号
        biz.put("refund_amount", amount.toPlainString());    // ★ 实退金额（不是订单总额）
        biz.put("out_request_no", refundNo);                 // ★ 幂等键
        biz.put("refund_reason", reason);
        request.setBizContent(biz.toJSONString());
        try {
            AlipayTradeRefundResponse response = alipayClient.execute(request);
            if (!REFUND_CODE.equals(response.getCode())){
                log.error("支付宝退款失败 orderNo={} refundNo={} code={} subCode={} subMsg={}",
                        orderNo, refundNo, response.getCode(), response.getSubCode(), response.getSubMsg());
                throw new BaseException("支付宝退款失败：" + response.getSubMsg());
            }
            log.info("支付宝退款成功 orderNo={} refundNo={} amount={}", orderNo, refundNo, amount);

        } catch (AlipayApiException e) {

            throw new BaseException("支付宝系统异常"+e.getMessage());
        }


    }

    @Override
    public boolean tryCloseTrade(String orderNo) {
        try {
            AlipayTradeQueryRequest request=new AlipayTradeQueryRequest();
            JSONObject jsonObject=new JSONObject();
            jsonObject.put("out_trade_no", orderNo);
            request.setBizContent(jsonObject.toJSONString());
            AlipayTradeQueryResponse response=alipayClient.execute(request);
            if (!SUCCESS_CODE.equals(response.getCode())){
                if (TRADE_NOT_EXIST.equals(response.getSubCode())) {
                    // 支付宝交易尚未创建，允许取消本地订单
                    // 主动取消时，已签发且未过期的支付表单仍可能有效
                    return true;
                }

                log.warn("支付宝查单失败 orderNo={} subCode={}",
                        orderNo, response.getSubCode());

                return false;
            }
            String status=response.getTradeStatus();
            if (TRADE_STATUS_FINISHED.equals(status)||TRADE_STATUS_SUCCESS.equals(status)){
                return false;
            }
            if (TRADE_CLOSED.equals(status)){
                return response.getSendPayDate()==null;
            }
            if (!TRADE_WAIT.equals(status)){
                return false;
            }
            AlipayTradeCloseRequest closeRequest =
                    new AlipayTradeCloseRequest();

            closeRequest.setBizContent(jsonObject.toJSONString());

            AlipayTradeCloseResponse closeResponse =
                    alipayClient.execute(closeRequest);

            if (!SUCCESS_CODE.equals(closeResponse.getCode())) {
                log.warn("支付宝关单失败 orderNo={} subCode={}",
                        orderNo, closeResponse.getSubCode());
                return false;
            }
            return true;

        }catch (AlipayApiException e){
            log.error("支付宝查单或关单异常 orderNo={}", orderNo, e);
            return false;
        }
    }


}
