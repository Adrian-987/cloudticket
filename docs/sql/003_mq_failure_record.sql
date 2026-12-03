-- ============================================================================
-- 云票 CloudTicket · P3 MQ 消费失败记录（业务侧死信）
--
-- 用途：消费者重试 3 次仍失败 → 落此表 + log.error 告警（替代官方 %DLQ%）
--        P4 对账补偿：扫 status=0 的记录 → 补单/回补/人工处理
-- 说明：只追加不修改业务语义；status 由补偿流程更新
-- ============================================================================

USE cloudticket;

CREATE TABLE IF NOT EXISTS `mq_failure_record` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `topic`       VARCHAR(64)  NOT NULL                COMMENT '主题',
    `msg_key`     VARCHAR(128) NULL                    COMMENT '业务标识（如 orderNo）',
    `msg_body`    TEXT         NULL                    COMMENT '消息体（JSON 原文）',
    `error_msg`   VARCHAR(512) NULL                    COMMENT '失败原因（异常摘要）',
    `retry_times` INT          NOT NULL DEFAULT 0      COMMENT '已重试次数',
    `status`      TINYINT      NOT NULL DEFAULT 0      COMMENT '状态：0待处理 1已补偿 2已忽略',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `create_user` BIGINT       NULL,
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `update_user` BIGINT       NULL,
    PRIMARY KEY (`id`),
    KEY `idx_msg_key` (`msg_key`),
    KEY `idx_status` (`status`)
) ENGINE = InnoDB COMMENT ='MQ 消费失败记录（业务侧死信）';
