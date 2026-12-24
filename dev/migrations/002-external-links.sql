-- 在 001 之后执行。沿用已核对的 @admin_role_id、@operator_id，暂停应用写入。
-- 仅处理尚未绑定权限、没有下级的 HTTP(S) 节点，保留 ID 和旧授权历史。
USE polaris;

DELIMITER //
CREATE PROCEDURE polaris_migrate_external_links()
BEGIN
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    START TRANSACTION;
    IF NOT EXISTS (
        SELECT 1 FROM roles r JOIN user_role_relations ur ON ur.role_id = r.id
        JOIN users u ON u.id = ur.user_id
        WHERE r.id = @admin_role_id AND r.system_admin = 1 AND r.status = 1
          AND u.id = @operator_id AND u.status = 1
          AND r.deleted_at IS NULL AND ur.deleted_at IS NULL AND u.deleted_at IS NULL
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '请指定启用的系统管理员角色及其有效成员';
    END IF;

    CREATE TEMPORARY TABLE legacy_links (
        id BIGINT PRIMARY KEY,
        code VARCHAR(32) NOT NULL,
        title VARCHAR(64) NOT NULL
    ) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

    INSERT INTO legacy_links (id, code, title)
    SELECT m.id, CONCAT('menu:link:', m.id), m.title
    FROM menus m
    WHERE m.deleted_at IS NULL AND m.type IN (0, 1) AND m.permission_id IS NULL
      AND m.builtin = 0 AND LOWER(m.path) REGEXP '^https?://'
      AND NOT EXISTS (SELECT 1 FROM menus child WHERE child.parent_id = m.id AND child.deleted_at IS NULL);

    IF EXISTS (
        SELECT 1 FROM legacy_links l JOIN role_menu_relations h ON h.menu_id = l.id
        HAVING COUNT(DISTINCT h.deleted_at) > 1 OR COUNT(*) <> COUNT(h.deleted_at)
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '旧菜单授权并非 001 单批归档，请核对角色范围';
    END IF;

    -- 独立生成权限，遇到已用权限码由唯一约束中止，防止继承其他授权。
    INSERT INTO permissions (name, code, description)
    SELECT title, code, '在侧栏显示外链菜单' FROM legacy_links;

    UPDATE menus m JOIN legacy_links l ON l.id = m.id
    JOIN permissions p ON p.code = l.code AND p.deleted_at IS NULL
    SET m.type = 1, m.permission_id = p.id, m.target = '_blank', m.component = NULL,
        m.redirect = NULL, m.cacheable = 0, m.hide_children_in_menu = 0;

    -- 001 将旧版角色菜单关系整体归档。只对本批旧节点恢复原角色，并授予受保护的管理员。
    INSERT INTO role_permission_relations (role_id, permission_id, create_by)
    SELECT DISTINCT r.id, m.permission_id, @operator_id
    FROM legacy_links l JOIN menus m ON m.id = l.id
    JOIN roles r ON r.deleted_at IS NULL AND (r.id = @admin_role_id OR EXISTS (
        SELECT 1 FROM role_menu_relations h WHERE h.menu_id = m.id AND h.role_id = r.id
          AND h.deleted_at IS NOT NULL
    ));

    DROP TEMPORARY TABLE legacy_links;
    COMMIT;
END//
DELIMITER ;
CALL polaris_migrate_external_links();
DROP PROCEDURE polaris_migrate_external_links;
