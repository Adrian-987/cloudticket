-- ============================================================================
-- 云票 CloudTicket · P5 新增表结构
-- 前置：已执行 001_cloudticket_p1_schema.sql、004_p4_schema.sql
-- 内容：post（社区帖子）、post_like（点赞关系）、comment（演出评论区）、
--       points_log（积分流水）+ coupon 增补字段 points_cost
-- 说明：P5 不新增 MQ 消息与定时任务；金额仍只出现在既有券/订单表，本脚本不改金额字段；
--       user.points 为 P1 已有字段（冗余余额，以 points_log 流水为准）
-- ============================================================================

USE cloudticket;

-- ----------------------------------------------------------------------------
-- 1. 社区帖子
--    用途：用户发帖（title + content，写时经敏感词过滤）；逻辑删除
--    点赞真值见 post_like（唯一键判重），like_count 为展示冗余计数
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `post`;
CREATE TABLE `post` (
  `id`          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`     BIGINT        NOT NULL                COMMENT '作者用户 id',
  `title`       VARCHAR(100)  NOT NULL                COMMENT '标题（敏感词过滤后）',
  `content`     VARCHAR(2000) NOT NULL                COMMENT '内容（敏感词过滤后）',
  `like_count`  INT           NOT NULL DEFAULT 0      COMMENT '点赞数（冗余计数，展示用）',
  `is_deleted`  TINYINT       NOT NULL DEFAULT 0      COMMENT '逻辑删除：0 正常 1 已删除',
  `create_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`, `id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '社区帖子';

-- ----------------------------------------------------------------------------
-- 2. 帖子点赞关系
--    用途：谁赞过哪张帖（数据库为事实来源）；唯一键防重复点赞；
--          Redis Set 为判重快路径、ZSet 为热帖榜排序，均可由本表重建
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `post_like`;
CREATE TABLE `post_like` (
  `id`          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
  `post_id`     BIGINT   NOT NULL                COMMENT '帖子 id',
  `user_id`     BIGINT   NOT NULL                COMMENT '点赞用户 id',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_post_user` (`post_id`, `user_id`),
  KEY `idx_user_id` (`user_id`, `post_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '社区帖子点赞关系';

-- ----------------------------------------------------------------------------
-- 3. 演出评论区
--    结构：二级扁平。一级评论 root_id = 0；回复 root_id = 所属一级评论 id（不能回复回复）
--    说明：回复冗余存所属一级评论的 show_id；reply_count 仅一级评论维护；
--          一级评论删除后其下回复保留但查询不可见；仅购票用户可评论
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `comment`;
CREATE TABLE `comment` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `show_id`     BIGINT       NOT NULL                COMMENT '演出 id（回复冗余存所属一级评论的 show_id）',
  `user_id`     BIGINT       NOT NULL                COMMENT '作者用户 id',
  `root_id`     BIGINT       NOT NULL DEFAULT 0      COMMENT '0 一级评论；>0 所属一级评论 id',
  `content`     VARCHAR(500) NOT NULL                COMMENT '内容（敏感词过滤后）',
  `reply_count` INT          NOT NULL DEFAULT 0      COMMENT '回复数（仅一级评论使用）',
  `is_deleted`  TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除：0 正常 1 已删除',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_show_root_id` (`show_id`, `root_id`, `id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '演出评论区（一级评论 + 扁平回复）';

-- ----------------------------------------------------------------------------
-- 4. 积分流水（只追加，不改不删的不可变账本）
--    用途：记录每次积分变动；user.points 为冗余余额，同事务更新
--    幂等：uk_user_biz(user_id, biz_no) 保证同一业务只记一次
--          biz_no 示例：SIGN:{userId}:{yyyyMMdd} / EXCHANGE:{userCouponId}
--    类型：1 签到奖励（+5）；2 积分兑换（-pointsCost）
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS `points_log`;
CREATE TABLE `points_log` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`       BIGINT       NOT NULL                COMMENT '用户 id',
  `change_amount` INT          NOT NULL                COMMENT '积分变动：正数=获得 负数=消耗',
  `type`          TINYINT      NOT NULL                COMMENT '类型：1 签到奖励 2 积分兑换',
  `biz_no`        VARCHAR(64)  NOT NULL                COMMENT '业务幂等号：SIGN:{userId}:{yyyyMMdd} / EXCHANGE:{userCouponId}',
  `remark`        VARCHAR(128) NULL                    COMMENT '展示文案快照：每日签到奖励 / 兑换优惠券：券名',
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_biz` (`user_id`, `biz_no`),
  KEY `idx_user_id` (`user_id`, `id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '积分流水（只追加，不可变账本）';

-- ----------------------------------------------------------------------------
-- 5. coupon 增补字段：积分兑换价
--    0  = 普通领取券（领取中心仅展示 points_cost = 0 的券）
--    >0 = 仅积分兑换券（不出现在领取中心，值 = 兑换所需积分）
--    只影响后续发放；已领取/已兑换的 user_coupon 为快照，不受影响
-- ----------------------------------------------------------------------------
ALTER TABLE `coupon`
  ADD COLUMN `points_cost` INT NOT NULL DEFAULT 0 COMMENT '积分兑换价：0 普通领取券 >0 仅积分兑换券（所需积分）' AFTER `status`;
