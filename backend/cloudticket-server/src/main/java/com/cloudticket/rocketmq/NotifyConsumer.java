package com.cloudticket.rocketmq;

import com.alibaba.fastjson.JSON;
import com.cloudticket.pojo.entity.Notify;
import com.cloudticket.pojo.entity.PaySuccessMessage;
import com.cloudticket.pojo.enums.NotifyType;
import com.cloudticket.service.NotifyService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@RocketMQMessageListener( topic = "cloudticket-order",
        selectorExpression = "PAY_SUCCESS",
        consumerGroup = "cloudticket-notify-consumer")
@Slf4j
@Component
public class NotifyConsumer extends AbstractMqConsumer{

    @Autowired
    NotifyService notifyService;

    @Override
    protected void handle(MessageExt msg) throws Exception {
        PaySuccessMessage body = JSON.parseObject(msg.getBody(), PaySuccessMessage.class);
        log.info("收到支付成功消息 orderNo={}", body.getOrderNo());
        Notify notify = Notify.builder()
                .userId(body.getUserId())
                .type(NotifyType.ORDER.getCode())
                .title("购票成功")
                .content("您已成功购买《" + body.getShowTitle() + "》，订单号 " + body.getOrderNo())
                .bizNo(body.getOrderNo())
                .isRead(0)
                .build();
        notifyService.save(notify);
    }
}
