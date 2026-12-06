package com.cloudticket.common.exception;

/**
 * MQ 业务异常（重试无意义的失败）
 * <p>
 * 语义区分：消费者捕获到本异常时【不再重试】，直接落 mq_failure_record 并 ACK。
 * 适用：DB 扣库存 0 行（超卖兜底）、消息体解析失败、字段缺失等"重试也不会成功"的场景。
 * <p>
 * 临时异常（DB 超时/死锁/网络抖动）仍用普通异常抛出 → 基类重试 3 次。
 */
public class MqBizException extends BaseException {

    public MqBizException(String message) {
        super(message);
    }
}
