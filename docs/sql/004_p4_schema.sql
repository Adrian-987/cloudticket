-- ============================================================================
-- 云票 CloudTicket · P4 新增表结构
-- 前置：已执行 001_cloudticket_p1_schema.sql（14 张 P1 表）
-- 内容：local_message（本地消息表）、remind（开售提醒预约）、notify（站内信）、
--       coupon（券模板）、user_coupon（用户券）+ orders 增补字段
-- 说明：金额统一 DECIMAL(10,2)；状态字段用 TINYINT 存数字；审计四字段沿用项目规范
-- ============================================================================

USE cloudticket;

-- ----------------------------------------------------------------------------
-- 1. 本地消息表（发件箱模式）
--    用途：业务事务内写入"待发消息"，事务提交后异步发送，发送失败的记录由定时任务重发
--    只用于 P4 新增的、无其他兜底的消息（PAY_SUCCESS）
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `local_message`;
CREATE TABLE `local_message` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `biz_no`          VARCHAR(64)  NOT NULL                COMMENT '业务号（唯一，防重复记录，如 orderNo:PAY_SUCCESS）',
  `topic_tag`       VARCHAR(64)  NOT NULL                COMMENT 'MQ 目标（topic:tag）',
  `payload`         TEXT         NOT NULL                COMMENT '消息内容（JSON）',
  `status`          TINYINT      NOT NULL DEFAULT 0      COMMENT '0 待发送 1 已发送 2 发送失败',
  `retry_count`     INT          NOT NULL DEFAULT 0      COMMENT '重试次数',
  `next_retry_time` DATETIME     NULL                    COMMENT '下次重试时间',
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `create_user`     BIGINT       NULL,
  `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `update_user`     BIGINT       NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_biz_no` (`biz_no`),
  KEY `idx_status_retry` (`status`, `next_retry_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '本地消息表（发件箱）';

-- ----------------------------------------------------------------------------
-- 2. 开售提醒预约
--    用途：用户对未开售演出预约提醒，定时任务扫描到点后写入站内信
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `remind`;
CREATE TABLE `remind` (
  `id`          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`     BIGINT   NOT NULL                COMMENT '预约用户',
  `show_id`     BIGINT   NOT NULL                COMMENT '演出 id',
  `session_id`  BIGINT   NULL                    COMMENT '场次 id（为空表示对整场演出预约）',
  `remind_time` DATETIME NOT NULL                COMMENT '提醒时间（开售时间前 5 分钟）',
  `status`      TINYINT  NOT NULL DEFAULT 0      COMMENT '0 待发送 1 已发送',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `create_user` BIGINT   NULL,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `update_user` BIGINT   NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_show_session` (`user_id`, `show_id`, `session_id`),
  KEY `idx_remind_status` (`remind_time`, `status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '开售提醒预约';

-- ----------------------------------------------------------------------------
-- 3. 站内信（用户消息中心）
--    用途：开售提醒、订单、退款、系统等通知；用户端消息中心拉取与标记已读
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `notify`;
CREATE TABLE `notify` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`     BIGINT       NOT NULL                COMMENT '接收用户',
  `type`        TINYINT      NOT NULL                COMMENT '1 开售提醒 2 订单 3 退款 4 系统',
  `title`       VARCHAR(100) NOT NULL                COMMENT '标题',
  `content`     VARCHAR(500) NULL                    COMMENT '内容',
  `biz_no`      VARCHAR(32)  NULL                    COMMENT '关联业务号（订单号/退款单号，用于跳转）',
  `is_read`     TINYINT      NOT NULL DEFAULT 0      COMMENT '0 未读 1 已读',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_biz_type` (`user_id`, `biz_no`, `type`),
  KEY `idx_user_time` (`user_id`, `create_time`),
  KEY `idx_user_read` (`user_id`, `is_read`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '站内信';

-- ----------------------------------------------------------------------------
-- 4. 优惠券模板
--    用途：平台（admin）维护的券模板；用户从领券中心领取
--    范围：P4 只支持满减券（type=1），折扣券预留
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `coupon`;
CREATE TABLE `coupon` (
  `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`          VARCHAR(64)   NOT NULL                COMMENT '券名称（如：满 200 减 30）',
  `type`          TINYINT       NOT NULL DEFAULT 1      COMMENT '1 满减 2 折扣（P4 仅实现满减）',
  `min_amount`    DECIMAL(10,2) NOT NULL DEFAULT 0.00   COMMENT '使用门槛（订单原价不低于该值）',
  `reduce_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00   COMMENT '满减金额',
  `valid_start`   DATETIME      NOT NULL                COMMENT '有效期开始',
  `valid_end`     DATETIME      NOT NULL                COMMENT '有效期结束（领取后的券过期时间取此值）',
  `total`         INT           NOT NULL DEFAULT 0      COMMENT '发行总量（必须 > 0，超过上限不可再领）',
  `issued`        INT           NOT NULL DEFAULT 0      COMMENT '已领取数量',
  `status`        TINYINT       NOT NULL DEFAULT 1      COMMENT '0 停用 1 启用',
  `create_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `create_user`   BIGINT        NULL,
  `update_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `update_user`   BIGINT        NULL,
  PRIMARY KEY (`id`),
  KEY `idx_status_valid` (`status`, `valid_end`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '优惠券模板';

-- ----------------------------------------------------------------------------
-- 5. 用户持有券
--    用途：记录用户领取的每一张券及其使用状态
--    快照说明：领取时把模板的 reduce_amount / min_amount / valid_end 复制进来，
--              之后模板改价不影响已领取的券
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `user_coupon`;
CREATE TABLE `user_coupon` (
  `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `coupon_id`     BIGINT        NOT NULL                COMMENT '券模板 id',
  `user_id`       BIGINT        NOT NULL                COMMENT '持有人',
  `status`        TINYINT       NOT NULL DEFAULT 0      COMMENT '0 未使用 1 已使用（已过期由 expire_time <= now 查询派生，不落库）',
  `order_id`      BIGINT        NULL                    COMMENT '使用的订单 id',
  `reduce_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00   COMMENT '快照：满减金额',
  `min_amount`    DECIMAL(10,2) NOT NULL DEFAULT 0.00   COMMENT '快照：使用门槛',
  `expire_time`   DATETIME      NOT NULL                COMMENT '快照：过期时间',
  `get_time`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '领取时间',
  `use_time`      DATETIME      NULL                    COMMENT '使用时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_coupon` (`user_id`, `coupon_id`),
  KEY `idx_user_status` (`user_id`, `status`),
  KEY `idx_order` (`order_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户持有券';

-- ----------------------------------------------------------------------------
-- 6. orders 增补字段（优惠券相关）
--    discount_amount：本单优惠金额；coupon_id / user_coupon_id：使用的券
-- ----------------------------------------------------------------------------
-- 注意：`discount_amount`、`coupon_id` 在 P1 建表时已存在，此处只补 `user_coupon_id`
ALTER TABLE `orders`
  ADD COLUMN `user_coupon_id` BIGINT NULL COMMENT '用户券 id' AFTER `coupon_id`;

-- ============================================================================
-- 说明：
-- 1. refund 表已在 001 中建立，P4 增补 retry_count / next_retry_time（执行过可跳过）：
--      ALTER TABLE refund ADD COLUMN retry_count INT NOT NULL DEFAULT 0 AFTER audit_remark,
--                        ADD COLUMN next_retry_time DATETIME NULL AFTER retry_count;
-- 2. mq_failure_record 表见 003_mq_failure_record.sql
-- ============================================================================
