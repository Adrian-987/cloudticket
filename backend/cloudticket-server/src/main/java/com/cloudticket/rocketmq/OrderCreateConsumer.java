package com.cloudticket.rocketmq;


import com.alibaba.fastjson.JSON;
import com.cloudticket.common.constant.CacheKey;
import com.cloudticket.common.exception.BaseException;
import com.cloudticket.pojo.dto.OrderCreateItemMessage;
import com.cloudticket.pojo.dto.OrderCreateMessage;
import com.cloudticket.pojo.dto.StockFlowDTO;
import com.cloudticket.pojo.enums.StockFlowStatus;
import com.cloudticket.service.OrderService;
import com.cloudticket.service.ShowService;
import com.cloudticket.service.StockService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.redisson.client.RedisClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.TimeUnit;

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

    @Autowired
    RedissonClient redissonClient;

    @Autowired
    StockService stockService;

    @Override
    protected void handle(MessageExt msg) throws Exception {
        OrderCreateMessage body = JSON.parseObject(msg.getBody(), OrderCreateMessage.class);
        log.info("收到订单创建消息 orderNo={} msgId={}", msg.getKeys(), msg.getMsgId());

        RLock rLock=redissonClient.getLock(CacheKey.ORDER_LOCK+body.getOrderNo());
        if (!rLock.tryLock(3, TimeUnit.SECONDS)){
            throw new BaseException("订单锁获取失败，等待MQ重试");
        }
        try {
            for (OrderCreateItemMessage message:body.getItems()){
                StockFlowDTO flow = stockService.flow(body.getOrderNo(), message.getCategoryId());
                if (flow==null){
                    throw new RuntimeException();
                }
                if (StockFlowStatus.RELEASED.name().equals(flow.getStatus())){
                    return;
                }
            }
            orderService.createOrderFromMq(body);
            redisStatus(body);
        } finally {
            if (rLock.isHeldByCurrentThread()){
                rLock.unlock();
            }
        }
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
