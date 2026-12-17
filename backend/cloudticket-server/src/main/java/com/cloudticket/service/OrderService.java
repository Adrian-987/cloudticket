package com.cloudticket.service;


import com.baomidou.mybatisplus.extension.service.IService;
import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.common.result.PageResult;
import com.cloudticket.pojo.dto.*;
import com.cloudticket.pojo.entity.Orders;
import com.cloudticket.pojo.vo.*;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Map;

public interface OrderService extends IService<Orders> {
    UserCreateOrderVO orderCreate(@Valid OrderCreateDTO orderCreateDTO);

    @Transactional(rollbackFor = Exception.class)
    void processPaySuccess(String orderNo, String tradeNo, BigDecimal TotalAmount, Map<String, String> params);

    CursorPageResult<UserOrderVO> orderUserPage(UserOrderPageQuery userOrderPageQuery);

    /** 订单详情（明细按票档聚合 + 票列表） */
    /** 订单详情（按 orderNo，P3 异步下单只能用业务号查） */
    UserOrderDetailVO orderDetail(String orderNo);

    /** 主办方订单分页（数据权限：只看自己名下） */
    PageResult<MerchantOrderVO> merchantOrderPage(MerchantOrderPageQuery query);

    /** 取消订单（按 orderNo） */
    void orderCancel(String orderNo);

    MerchantOrderDetailVO selectOrder(Long id);

    PageResult<AdminVipOrderVO> vipOrderPage(OrderVipPageQuery orderVipPageQuery);

    UserCreateVipVO userVipCreate(UserVipCreateDTO userVipCreateDTO);

    void createOrderFromMq(OrderCreateMessage body);

    void cancelTimeout(String orderNo);

     void doCancel(Orders order);

    void exportMerchantOrders(MerchantOrderPageQuery query, HttpServletResponse response) throws IOException;
}
