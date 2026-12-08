package com.cloudticket.controller.user;

import com.cloudticket.common.result.CursorPageResult;
import com.cloudticket.common.result.Result;
import com.cloudticket.pojo.dto.OrderCreateDTO;
import com.cloudticket.pojo.dto.UserOrderPageQuery;
import com.cloudticket.pojo.dto.UserVipCreateDTO;
import com.cloudticket.pojo.vo.UserCreateOrderVO;
import com.cloudticket.pojo.vo.UserCreateVipVO;
import com.cloudticket.pojo.vo.UserOrderDetailVO;
import com.cloudticket.pojo.vo.UserOrderVO;
import com.cloudticket.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/user")
public class UserOrderController {

    @Autowired
    OrderService orderService;

    @PostMapping("/orders")
    public Result<UserCreateOrderVO> orderCreate(@RequestBody @Valid OrderCreateDTO orderCreateDTO){
        UserCreateOrderVO userOrderVO=orderService.orderCreate(orderCreateDTO);
        return Result.success(userOrderVO);
    }

    @PostMapping("/pay/mock/{orderNo}")
    public Result orderPay(@PathVariable String orderNo){
        // 模拟支付回调：查订单金额后走统一处理
        com.cloudticket.pojo.entity.Orders order = orderService.getOne(
                com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery(com.cloudticket.pojo.entity.Orders.class)
                        .eq(com.cloudticket.pojo.entity.Orders::getOrderNo, orderNo));
        if (order == null) throw new com.cloudticket.common.exception.BaseException("订单不存在");
        orderService.processPaySuccess(orderNo, "MOCK_" + orderNo, order.getPayAmount(),
                java.util.Map.of("out_trade_no", orderNo, "trade_no", "MOCK_" + orderNo,
                        "total_amount", order.getPayAmount().toPlainString()));
        return Result.success();
    }

    @GetMapping("/orders/page")
    public Result<CursorPageResult<UserOrderVO>> orderPage(UserOrderPageQuery userOrderPageQuery){
        return Result.success(orderService.orderUserPage(userOrderPageQuery));
    }

    /** 订单详情（按 orderNo；P3 异步下单只返回业务号） */
    @GetMapping("/orders/{orderNo}")
    public Result<UserOrderDetailVO> orderDetail(@PathVariable String orderNo) {
        return Result.success(orderService.orderDetail(orderNo));
    }

    @PostMapping("/orders/{orderNo}/cancel")
    public Result orderCancel(@PathVariable String orderNo){
        orderService.orderCancel(orderNo);
        return Result.success();
    }

    @PostMapping("/vip/orders")
    public Result<UserCreateVipVO> userVipCreate(@RequestBody UserVipCreateDTO userVipCreateDTO){
        UserCreateVipVO userCreateVipVO=orderService.userVipCreate(userVipCreateDTO);
        return Result.success(userCreateVipVO);
    }
}
