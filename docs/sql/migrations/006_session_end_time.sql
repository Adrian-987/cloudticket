-- 仅供缺少 session_end_time 的旧开发库执行一次，新库使用 001 建表脚本。
ALTER TABLE show_session
    ADD COLUMN session_end_time DATETIME NULL COMMENT '演出结束时间' AFTER session_time;

-- 旧测试数据没有记录演出时长，暂按两小时估算。新场次必须填写实际结束时间。
UPDATE show_session
SET session_end_time = DATE_ADD(session_time, INTERVAL 2 HOUR),
    update_time = update_time
WHERE session_end_time IS NULL;

ALTER TABLE show_session
    MODIFY COLUMN session_end_time DATETIME NOT NULL COMMENT '演出结束时间',
    ADD INDEX idx_status_session_end (status, session_end_time);
