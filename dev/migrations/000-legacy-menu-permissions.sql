-- 仅供尚以 menus.permission 和 role_menu_relations 授权的旧版使用。
-- 先备份、停止写入，显式指定 @admin_role_id 和 @operator_id。成功后再执行 001。
USE polaris;

DELIMITER //
CREATE PROCEDURE polaris_check_legacy_menus()
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.tables
        WHERE table_schema = DATABASE() AND table_name IN ('permissions', 'role_permission_relations'))
       OR NOT EXISTS (SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'menus' AND column_name = 'permission') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '仅适用于尚未拆分权限表的菜单授权旧库';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM roles r JOIN user_role_relations ur ON ur.role_id = r.id
        JOIN users u ON u.id = ur.user_id
        WHERE r.id = @admin_role_id AND r.status = 1 AND u.status = 1 AND u.id = @operator_id) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '请指定启用的系统管理员角色及其有效成员';
    END IF;
    IF EXISTS (SELECT 1 FROM roles GROUP BY entity HAVING COUNT(*) > 1)
       OR EXISTS (SELECT 1 FROM users WHERE email IS NOT NULL GROUP BY email HAVING COUNT(*) > 1)
       OR (SELECT COUNT(DISTINCT tenant_id) FROM (SELECT tenant_id FROM roles UNION SELECT tenant_id FROM users) t) > 1 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '存在跨租户或重复角色、邮箱，需先人工核对';
    END IF;
    IF EXISTS (SELECT 1 FROM menus WHERE type = 2 AND (NULLIF(TRIM(permission), '') IS NULL
        OR OCTET_LENGTH(COALESCE(NULLIF(title, ''), permission)) > 64))
       OR EXISTS (SELECT 1 FROM menus WHERE type = 2 GROUP BY permission HAVING COUNT(*) > 1)
       OR EXISTS (SELECT 1 FROM menus WHERE type <> 2 AND (status <> 1 OR NULLIF(permission, '') IS NOT NULL)) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '旧接口权限缺失、共用或名称过长，或存在停用或带权限的前端节点，需核对映射';
    END IF;
    IF EXISTS (SELECT 1 FROM menus WHERE (path = '/system' AND (type <> 0 OR parent_id <> 0))
        OR (path = '/system/user' AND (type <> 1 OR parent_id NOT IN (SELECT id FROM menus WHERE path = '/system'))))
       OR EXISTS (SELECT 1 FROM menus WHERE path IN ('/system/role', '/system/permission', '/system/menu')
        OR url LIKE '/api/system/%') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '既有系统资源与内置路由冲突，请核对后再升级';
    END IF;
END//
DELIMITER ;
CALL polaris_check_legacy_menus();
DROP PROCEDURE polaris_check_legacy_menus;

-- 对齐应用写入要求，已有租户 ID、创建人、更新人均不改写。
ALTER TABLE users
    MODIFY tenant_id BIGINT NULL, MODIFY create_by BIGINT NULL, MODIFY update_by BIGINT NULL,
    ADD UNIQUE KEY uk_email (email);
ALTER TABLE roles
    MODIFY tenant_id BIGINT NULL, MODIFY create_by BIGINT NULL, MODIFY update_by BIGINT NULL,
    ADD UNIQUE KEY uk_entity (entity);
ALTER TABLE menus
    DROP CHECK menus_chk_2, DROP CHECK menus_chk_4,
    RENAME COLUMN `order` TO sort,
    RENAME COLUMN hidden_header TO hide_header,
    RENAME COLUMN hidden_children TO hide_children_in_menu,
    ADD COLUMN permission_id BIGINT DEFAULT NULL;
ALTER TABLE menus
    ADD CHECK (hide_header IN (0, 1)),
    ADD CHECK (hide_children_in_menu IN (0, 1));

CREATE TABLE permissions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARBINARY(64) NOT NULL,
    code VARCHAR(32) NOT NULL,
    status TINYINT NOT NULL DEFAULT 1,
    description VARBINARY(128) DEFAULT '',
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_code (code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE role_permission_relations (
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    create_by BIGINT DEFAULT NULL,
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (role_id, permission_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

START TRANSACTION;
-- 保留旧节点、接口及授权记录的原始 ID。将停用状态一并带入权限定义。
INSERT INTO permissions (name, code, status, create_time, update_time)
SELECT COALESCE(NULLIF(title, ''), permission), permission, status, create_time, update_time
FROM menus WHERE type = 2 ORDER BY id;
UPDATE menus m JOIN permissions p ON p.code = m.permission
SET m.permission_id = p.id, m.update_time = m.update_time WHERE m.type = 2;
INSERT INTO role_permission_relations (role_id, permission_id, create_by, create_time)
SELECT r.role_id, m.permission_id, r.create_by, r.create_time
FROM role_menu_relations r JOIN menus m ON m.id = r.menu_id WHERE m.type = 2;

-- 旧数据可能含 UTF-8 BOM 和空串，空串不应参与接口唯一键。
UPDATE menus SET name = SUBSTRING(name, 4), update_time = update_time WHERE LEFT(name, 3) = 0xEFBBBF;
UPDATE menus SET url = NULLIF(url, ''), method = NULLIF(method, ''), path = NULLIF(path, ''),
    update_time = update_time;
-- index 由 Vue 根布局使用，旧目录只更改路由名，不改变 ID 和访问路径。
UPDATE menus SET name = CONCAT('LegacyIndex', id), update_time = update_time WHERE type = 0 AND name = 'index';
UPDATE menus SET name = 'System', component = NULL, redirect = '/system/user', icon_path = 'setting'
WHERE path = '/system' AND type = 0;
UPDATE menus SET name = 'SystemUser', component = 'system/user/index', icon_path = 'user'
WHERE path = '/system/user' AND type = 1;
COMMIT;
