-- 适用于完成 001、002 后的数据库。停写、备份并选定目标库后仅执行一次。
USE polaris;

ALTER TABLE users ADD COLUMN session_version BIGINT NOT NULL DEFAULT 0 COMMENT '会话版本';

CREATE TABLE IF NOT EXISTS cleanup_tasks (
    id CHAR(36) NOT NULL,
    kind VARCHAR(16) NOT NULL,
    target_id BIGINT NOT NULL,
    session_version BIGINT DEFAULT NULL,
    state VARCHAR(12) NOT NULL DEFAULT 'PENDING',
    failures INT NOT NULL DEFAULT 0,
    next_attempt_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    claim_id CHAR(36) DEFAULT NULL,
    last_error VARCHAR(128) DEFAULT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_cleanup_due (state, next_attempt_at),
    CONSTRAINT chk_cleanup_kind CHECK (kind IN ('SESSION','ROLE','PERMISSION')),
    CONSTRAINT chk_cleanup_state CHECK (state IN ('PENDING','RUNNING','DONE','FAILED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='事务提交后的会话和缓存清理任务';
