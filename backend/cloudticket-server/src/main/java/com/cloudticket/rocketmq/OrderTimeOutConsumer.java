package com.cloudticket.rocketmq;

import com.alibaba.fastjson.JSON;
import com.cloudticket.service.OrderService;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RocketMQMessageListener(topic = "cloudticket-order", selectorExpression = "CANCEL",
        consumerGroup = "cloudticket-order-timeout-consumer")
public class OrderTimeOutConsumer extends AbstractMqConsumer{

    @Autowired
    OrderService orderService;

    @Override
    protected void handle(MessageExt msg) throws Exception {
        Map<String, Object> body = JSON.parseObject(msg.getBody(), Map.class);
        orderService.cancelTimeout((String) body.get("orderNo"));
    }
}
