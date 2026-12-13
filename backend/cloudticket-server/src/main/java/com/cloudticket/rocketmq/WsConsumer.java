package com.cloudticket.rocketmq;

import com.alibaba.fastjson.JSON;
import com.cloudticket.handler.BroadcastHandler;
import com.cloudticket.handler.MerchantOrderHandler;
import com.cloudticket.pojo.entity.PaySuccessMessage;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RocketMQMessageListener(topic = "cloudticket-order",
        selectorExpression = "PAY_SUCCESS",
        consumerGroup = "cloudticket-ws-consumer")
public class WsConsumer extends AbstractMqConsumer {

    @Autowired
    BroadcastHandler broadcastHandler;
    @Autowired
    MerchantOrderHandler merchantOrderHandler;

    @Override
    protected void handle(MessageExt msg) throws Exception {
        PaySuccessMessage body = JSON.parseObject(msg.getBody(), PaySuccessMessage.class);

        // ① 播报（内部采样 3 条/秒）
        broadcastHandler.publish(body.getUserPhone() + " 购买了《" + body.getShowTitle() + "》");

        // ② 商户来单（只累加，10 秒后由定时任务推）
        merchantOrderHandler.addOrder(body.getMerchantId(), body.getPayAmount());

        log.info("WS 消费者处理完成 orderNo={}", body.getOrderNo());
    }
}