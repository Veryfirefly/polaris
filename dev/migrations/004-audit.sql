-- 升级前备份并停写，先执行 003。MySQL DDL 隐式提交，遇错停止并从备份恢复。
USE polaris;
SET @admin_role_id = (SELECT id FROM roles WHERE admin_key = 1 AND status = 1);
SET @system_id = (SELECT id FROM menus WHERE name = 'System' AND deleted_at IS NULL);
DELIMITER //
CREATE PROCEDURE polaris_check_audit_upgrade()
BEGIN
    IF (SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE()
          AND table_name IN ('operation_log', 'user_login_history')) <> 2 OR EXISTS (
        SELECT 1 FROM information_schema.tables WHERE table_schema = DATABASE()
          AND table_name IN ('audit_user_operation', 'audit_user_login_history', 'infra_audit_task')
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '原日志表缺失或目标表已存在，请检查升级基线';
    END IF;
    IF @system_id IS NULL OR NOT EXISTS (
        SELECT 1 FROM user_role_relations r JOIN users u ON r.user_id = u.id
        WHERE r.role_id = @admin_role_id AND r.deleted_at IS NULL AND u.deleted_at IS NULL
          AND u.status = 1 AND u.id = @operator_id
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '请核对系统管理目录并将 @operator_id 设为有效系统管理员 ID';
    END IF;
    IF EXISTS (SELECT 1 FROM permissions WHERE deleted_at IS NULL AND code LIKE 'audit:%')
       OR EXISTS (SELECT 1 FROM menus WHERE deleted_at IS NULL AND
           (name LIKE '%SystemAudit%' OR path LIKE '/system/audit/%' OR url LIKE '/api/system/audit/%')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '请先核对已有审计权限或菜单，防止错误授权';
    END IF;
END//
DELIMITER ;
CALL polaris_check_audit_upgrade();
DROP PROCEDURE polaris_check_audit_upgrade;

RENAME TABLE
    tenants TO sys_tenant,
    users TO sys_user,
    roles TO sys_role,
    menus TO sys_menu,
    permissions TO sys_permission,
    tenant_menu_config TO sys_tenant_menu_config,
    user_role_relations TO sys_user_role_relation,
    role_menu_relations TO sys_role_menu_relation,
    role_permission_relations TO sys_role_permission_relation,
    permission_dependencies TO sys_permission_dependency,
    cleanup_tasks TO infra_cleanup_task;

CREATE TABLE IF NOT EXISTS audit_user_login_history (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT DEFAULT NULL,
    account VARCHAR(128) NOT NULL,
    event_id CHAR(36) NOT NULL,
    request_id CHAR(36) NOT NULL,
    operator_id BIGINT DEFAULT NULL,
    result VARCHAR(24) NOT NULL,
    failure_reason VARCHAR(64) DEFAULT NULL,
    user_agent VARCHAR(512) DEFAULT NULL,
    device_type VARCHAR(16) NOT NULL DEFAULT 'UNKNOWN',
    district VARCHAR(64) DEFAULT NULL,
    event_type VARCHAR(24) NOT NULL,
    os VARCHAR(64), os_version VARCHAR(64), platform VARCHAR(64),
    browser VARCHAR(64), browser_version VARCHAR(64), engine VARCHAR(64), engine_version VARCHAR(64),
    ip_addr VARCHAR(64), country VARCHAR(64), province VARCHAR(64), city VARCHAR(64), isp VARCHAR(64),
    create_time TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE KEY uk_event (event_id),
    KEY idx_request (request_id),
    KEY idx_user_time (user_id, create_time),
    KEY idx_ip_time (ip_addr, create_time),
    KEY idx_result_time (result, create_time),
    KEY idx_time (create_time, id),
    KEY idx_event_time (event_type, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户登录和登出历史';

CREATE TABLE IF NOT EXISTS audit_user_operation (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT DEFAULT NULL,
    account VARCHAR(128) NOT NULL,
    event_id CHAR(36) NOT NULL,
    request_id CHAR(36) NOT NULL,
    operator_id BIGINT DEFAULT NULL,
    result VARCHAR(24) NOT NULL,
    failure_reason VARCHAR(64) DEFAULT NULL,
    user_agent VARCHAR(512) DEFAULT NULL,
    device_type VARCHAR(16) NOT NULL DEFAULT 'UNKNOWN',
    district VARCHAR(64) DEFAULT NULL,
    nickname VARBINARY(128) DEFAULT NULL,
    target_id BIGINT DEFAULT NULL,
    operation_name VARCHAR(128) NOT NULL,
    permission_code VARCHAR(32) DEFAULT NULL,
    url VARCHAR(512) NOT NULL,
    req_method VARCHAR(32) NOT NULL,
    parameter TEXT DEFAULT NULL,
    response TEXT DEFAULT NULL,
    changes TEXT DEFAULT NULL,
    session_state VARCHAR(16) DEFAULT NULL,
    geo_location VARCHAR(64) DEFAULT NULL COMMENT '历史地址',
    legacy_payload TINYINT NOT NULL DEFAULT 0 COMMENT '迁入的旧请求与响应仅离线留存',
    os VARCHAR(64), os_version VARCHAR(64), platform VARCHAR(64),
    browser VARCHAR(64), browser_version VARCHAR(64), engine VARCHAR(64), engine_version VARCHAR(64),
    ip_addr VARCHAR(64), country VARCHAR(64), province VARCHAR(64), city VARCHAR(64), isp VARCHAR(64),
    create_time TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE KEY uk_event (event_id),
    KEY idx_request (request_id),
    KEY idx_user_time (user_id, create_time),
    KEY idx_ip_time (ip_addr, create_time),
    KEY idx_result_time (result, create_time),
    KEY idx_time (create_time, id),
    KEY idx_operation_time (operation_name, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户操作审计';

CREATE TABLE IF NOT EXISTS infra_audit_task (
    id CHAR(36) PRIMARY KEY COMMENT '审计事件唯一标识',
    payload JSON DEFAULT NULL COMMENT '仅保留脱敏数据，成功即清空',
    state VARCHAR(12) NOT NULL DEFAULT 'PENDING',
    failures INT NOT NULL DEFAULT 0,
    next_attempt_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    claim_id CHAR(36) DEFAULT NULL,
    last_error VARCHAR(128) DEFAULT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    KEY idx_audit_due (state, next_attempt_at),
    KEY idx_audit_retention (state, updated_at),
    CHECK (state IN ('PENDING','RUNNING','DONE','FAILED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='异步审计任务';

START TRANSACTION;
INSERT INTO audit_user_login_history (
    id, user_id, account, os, os_version, platform, browser, browser_version,
    engine, engine_version, ip_addr, create_time, event_id, request_id, operator_id, result,
    country, province, city, isp, device_type, event_type)
SELECT id, user_id, account, os, os_version, platform, browser, browser_version,
    engine, engine_version, ip_addr, create_time, UUID(), UUID(), user_id,
    'SUCCESS', country, province, city, isp, IF(is_mobile, 'MOBILE', 'DESKTOP'),
    CASE login_status WHEN 0 THEN 'LOGIN_SUCCESS' WHEN 1 THEN 'LOGOUT' WHEN 2 THEN 'LEGACY_RENEWAL' ELSE 'LEGACY' END
FROM user_login_history;
INSERT INTO audit_user_operation (
    id, user_id, account, os, os_version, platform, browser, browser_version,
    engine, engine_version, ip_addr, create_time, event_id, request_id, operator_id, result,
    nickname, geo_location, url, req_method, parameter, response, operation_name, legacy_payload)
SELECT id, user_id, account, os, os_version, platform, browser, browser_version,
    engine, engine_version, ip_addr, create_time, UUID(), UUID(), user_id,
    IF(status = 1, 'SUCCESS', 'SYSTEM_ERROR'), nickname, geo_location, url, req_method, parameter, response, '历史操作', 1
FROM operation_log;

SOURCE dev/audit-resources.sql
COMMIT;
-- 旧字段中的请求和响应仅保留供离线审计，查询接口不返回历史原文。
DROP TABLE user_login_history, operation_log;
