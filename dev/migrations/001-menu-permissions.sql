-- MySQL 8，一次性升级。先备份并停止写入。须在同一会话显式设置 @admin_role_id 与 @operator_id。
-- 从仓库根目录以遇错即停的 mysql 批处理模式执行。不要使用 --force。DDL 会隐式提交。
USE polaris;

DELIMITER //
CREATE PROCEDURE polaris_check_menu_upgrade()
BEGIN
    IF NOT EXISTS (SELECT 1 FROM roles r JOIN user_role_relations ur ON ur.role_id = r.id
        JOIN users u ON u.id = ur.user_id
        WHERE r.id = @admin_role_id AND r.status = 1 AND u.status = 1 AND u.id = @operator_id) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '请指定启用的系统管理员角色及该角色下的有效操作人';
    END IF;
    IF EXISTS (SELECT 1 FROM menus WHERE type = 2 AND parent_id = 0 AND name NOT IN
        ('ApiSystemUsersList', 'ApiSystemUsersDetail', 'ApiSystemUsersCreate', 'ApiSystemUsersUpdate', 'ApiSystemUsersDelete', 'ApiSystemRolesList', 'ApiSystemRolesDetail', 'ApiSystemRolesCreate', 'ApiSystemRolesUpdate', 'ApiSystemRolesDelete', 'ApiSystemPermissions')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '存在未归属的自定义接口，请在升级前确认其父菜单';
    END IF;
    IF EXISTS (SELECT 1 FROM menus child LEFT JOIN menus parent ON parent.id = child.parent_id
        WHERE child.parent_id <> 0 AND (parent.id IS NULL OR (child.type IN (0, 1) AND parent.type <> 0)
        OR (child.type = 2 AND parent.type <> 1))) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '存在无效的父子层级，请先核对目录、菜单和接口';
    END IF;
    IF EXISTS (SELECT 1 FROM menus WHERE name IS NULL OR type = 2 AND (permission_id IS NULL OR url IS NULL OR method IS NULL))
       OR EXISTS (SELECT 1 FROM menus WHERE path IS NOT NULL GROUP BY path HAVING COUNT(*) > 1)
       OR EXISTS (SELECT 1 FROM menus WHERE type = 2 GROUP BY method, url HAVING COUNT(*) > 1) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '菜单存在缺失标识或重复路径，请先核对';
    END IF;
    IF EXISTS (SELECT 1 FROM permissions WHERE code IN ('system:user:manage','system:role:manage','system:permission:assign') AND status <> 1)
       OR EXISTS (SELECT 1 FROM permissions WHERE code IN ('system:user:query', 'system:user:create', 'system:user:update', 'system:user:status', 'system:user:delete', 'system:role:query', 'system:role:create', 'system:role:update', 'system:role:status', 'system:role:delete', 'system:menu:query', 'system:menu:create', 'system:menu:update', 'system:menu:delete', 'system:permission:manage')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '权限码冲突或旧管理权限被禁用，请先核对权限映射';
    END IF;
    IF EXISTS (SELECT 1 FROM menus m JOIN permissions p ON p.id = m.permission_id
        WHERE p.code IN ('system:user:manage','system:role:manage') AND m.name NOT IN
        ('ApiSystemUsersList', 'ApiSystemUsersDetail', 'ApiSystemUsersCreate', 'ApiSystemUsersUpdate', 'ApiSystemUsersDelete', 'ApiSystemRolesList', 'ApiSystemRolesDetail', 'ApiSystemRolesCreate', 'ApiSystemRolesUpdate', 'ApiSystemRolesDelete')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '存在绑定旧管理权限的自定义接口，请先确认映射';
    END IF;
END//
DELIMITER ;
CALL polaris_check_menu_upgrade();
DROP PROCEDURE polaris_check_menu_upgrade;

ALTER TABLE users
    DROP INDEX uk_account, DROP INDEX uk_email,
    ADD COLUMN deleted_at DATETIME(6) DEFAULT NULL COMMENT '逻辑删除时间',
    ADD COLUMN deleted_by BIGINT DEFAULT NULL COMMENT '删除人',
    ADD COLUMN active_key TINYINT GENERATED ALWAYS AS (IF(deleted_at IS NULL, 1, NULL)) STORED,
    ADD UNIQUE KEY uk_account (account, active_key),
    ADD UNIQUE KEY uk_email (email, active_key);

ALTER TABLE roles
    DROP INDEX uk_tenant_role, DROP INDEX uk_entity,
    ADD COLUMN system_admin TINYINT NOT NULL DEFAULT 0,
    ADD COLUMN deleted_at DATETIME(6) DEFAULT NULL COMMENT '逻辑删除时间',
    ADD COLUMN deleted_by BIGINT DEFAULT NULL COMMENT '删除人',
    ADD COLUMN admin_key TINYINT GENERATED ALWAYS AS (IF(system_admin = 1 AND deleted_at IS NULL, 1, NULL)) STORED,
    ADD COLUMN active_key TINYINT GENERATED ALWAYS AS (IF(deleted_at IS NULL, 1, NULL)) STORED,
    ADD UNIQUE KEY uk_entity (entity, active_key),
    ADD UNIQUE KEY uk_system_admin (admin_key);

ALTER TABLE menus
    DROP INDEX uk_name,
    ADD COLUMN builtin TINYINT NOT NULL DEFAULT 0,
    ADD COLUMN deleted_at DATETIME(6) DEFAULT NULL COMMENT '逻辑删除时间',
    ADD COLUMN deleted_by BIGINT DEFAULT NULL COMMENT '删除人',
    ADD COLUMN active_key TINYINT GENERATED ALWAYS AS (IF(deleted_at IS NULL, 1, NULL)) STORED,
    ADD UNIQUE KEY uk_name (name, active_key),
    ADD UNIQUE KEY uk_route (path, active_key),
    ADD UNIQUE KEY uk_endpoint (method, url, active_key);

ALTER TABLE permissions
    DROP INDEX uk_code,
    ADD COLUMN builtin TINYINT NOT NULL DEFAULT 0,
    ADD COLUMN deleted_at DATETIME(6) DEFAULT NULL COMMENT '逻辑删除时间',
    ADD COLUMN deleted_by BIGINT DEFAULT NULL COMMENT '删除人',
    ADD COLUMN active_key TINYINT GENERATED ALWAYS AS (IF(deleted_at IS NULL, 1, NULL)) STORED,
    ADD UNIQUE KEY uk_code (code, active_key);

ALTER TABLE user_role_relations
    DROP PRIMARY KEY,
    ADD COLUMN id BIGINT NOT NULL AUTO_INCREMENT,
    ADD COLUMN deleted_at DATETIME(6) DEFAULT NULL COMMENT '逻辑删除时间',
    ADD COLUMN deleted_by BIGINT DEFAULT NULL COMMENT '删除人',
    ADD COLUMN active_key TINYINT GENERATED ALWAYS AS (IF(deleted_at IS NULL, 1, NULL)) STORED,
    ADD PRIMARY KEY (id),
    ADD UNIQUE KEY uk_active (user_id, role_id, active_key),
    ADD KEY idx_reverse (role_id, active_key);

ALTER TABLE role_permission_relations
    DROP PRIMARY KEY,
    ADD COLUMN id BIGINT NOT NULL AUTO_INCREMENT,
    ADD COLUMN deleted_at DATETIME(6) DEFAULT NULL COMMENT '逻辑删除时间',
    ADD COLUMN deleted_by BIGINT DEFAULT NULL COMMENT '删除人',
    ADD COLUMN active_key TINYINT GENERATED ALWAYS AS (IF(deleted_at IS NULL, 1, NULL)) STORED,
    ADD PRIMARY KEY (id),
    ADD UNIQUE KEY uk_active (role_id, permission_id, active_key),
    ADD KEY idx_reverse (permission_id, active_key);

ALTER TABLE role_menu_relations
    DROP PRIMARY KEY,
    ADD COLUMN id BIGINT NOT NULL AUTO_INCREMENT,
    ADD COLUMN deleted_at DATETIME(6) DEFAULT NULL COMMENT '逻辑删除时间',
    ADD COLUMN deleted_by BIGINT DEFAULT NULL COMMENT '删除人',
    ADD COLUMN active_key TINYINT GENERATED ALWAYS AS (IF(deleted_at IS NULL, 1, NULL)) STORED,
    ADD PRIMARY KEY (id),
    ADD UNIQUE KEY uk_active (role_id, menu_id, active_key),
    ADD KEY idx_reverse (menu_id, active_key);

CREATE TABLE IF NOT EXISTS permission_dependencies
(
    permission_id BIGINT NOT NULL,
    required_id BIGINT NOT NULL,
    create_by BIGINT DEFAULT NULL,
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id BIGINT NOT NULL AUTO_INCREMENT,
    deleted_at DATETIME(6) DEFAULT NULL COMMENT '逻辑删除时间',
    deleted_by BIGINT DEFAULT NULL COMMENT '删除人',
    active_key TINYINT GENERATED ALWAYS AS (IF(deleted_at IS NULL, 1, NULL)) STORED,
    PRIMARY KEY (id),
    UNIQUE KEY uk_active (permission_id, required_id, active_key),
    KEY idx_reverse (required_id, active_key),
    CHECK (permission_id <> required_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '权限依赖历史';

START TRANSACTION;
UPDATE roles SET system_admin = 1 WHERE id = @admin_role_id;
SOURCE dev/migrations/001-system-resources.sql

-- 原授权按业务操作拆分。角色维护权限不会隐式获得授权能力。
INSERT INTO role_permission_relations (role_id, permission_id, create_by)
SELECT r.role_id, target.id, @operator_id
FROM role_permission_relations r
JOIN permissions legacy ON legacy.id = r.permission_id
JOIN permissions target ON target.builtin = 1 AND target.deleted_at IS NULL
WHERE r.deleted_at IS NULL AND (
    (legacy.code = 'system:user:manage' AND (target.code LIKE 'system:user:%' OR target.code = 'system:role:query'))
    OR (legacy.code = 'system:role:manage' AND target.code LIKE 'system:role:%')
    OR (legacy.code = 'system:permission:assign' AND target.code = 'system:role:query'))
ON DUPLICATE KEY UPDATE create_by = role_permission_relations.create_by;

UPDATE role_permission_relations r JOIN permissions p ON p.id = r.permission_id
SET r.deleted_at = CURRENT_TIMESTAMP(6), r.deleted_by = @operator_id
WHERE p.code IN ('system:user:manage','system:role:manage') AND r.deleted_at IS NULL;
UPDATE permissions SET deleted_at = CURRENT_TIMESTAMP(6), deleted_by = @operator_id
WHERE code IN ('system:user:manage','system:role:manage');
UPDATE role_menu_relations SET deleted_at = CURRENT_TIMESTAMP(6), deleted_by = @operator_id
WHERE deleted_at IS NULL;
COMMIT;
