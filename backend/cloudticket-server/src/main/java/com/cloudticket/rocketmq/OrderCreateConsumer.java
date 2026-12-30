package com.cloudticket.rocketmq;


import com.alibaba.fastjson.JSON;
import com.cloudticket.common.constant.CacheKey;
import com.cloudticket.pojo.dto.OrderCreateItemMessage;
import com.cloudticket.pojo.dto.OrderCreateMessage;
import com.cloudticket.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Slf4j
@RocketMQMessageListener(topic = "cloudticket-order" ,selectorExpression = "CREATE",consumerGroup = "cloudticket-order-create-consumer")
public class OrderCreateConsumer extends AbstractMqConsumer{

    @Autowired
    OrderService orderService;

    @Autowired
    StringRedisTemplate stringRedisTemplate;

    @Autowired
    MqProducer mqProducer;

    @Override
    protected void handle(MessageExt msg) throws Exception {
        OrderCreateMessage body = JSON.parseObject(msg.getBody(), OrderCreateMessage.class);
        log.info("收到订单创建消息 orderNo={} msgId={}", msg.getKeys(), msg.getMsgId());
        orderService.createOrderFromMq(body);
        redisStatus(body);
        mqProducer.sendDelay("cloudticket-order:CANCEL",              // ← topic:tag
                Map.of("orderNo", body.getOrderNo()),
                body.getOrderNo(),
                15 * 60+10);

    }

    private void redisStatus(OrderCreateMessage body){
        for (OrderCreateItemMessage itemMessage:body.getItems()) {
            stringRedisTemplate.opsForHash().put(
                    CacheKey.ORDER_STOCK + body.getOrderNo() + ":" + itemMessage.getCategoryId(),
                    "status", "ORDERED");
        }
    }

}
