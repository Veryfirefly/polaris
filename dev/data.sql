-- 仅供全新安装。以仓库根目录为工作目录，使用 mysql 客户端加载本文件。
-- 首位管理员账号由部署人员创建，显式设置 @operator_id 为该用户 ID。不预置口令。
USE polaris;
DELIMITER //
CREATE PROCEDURE polaris_check_first_admin()
BEGIN
    IF NOT EXISTS (SELECT 1 FROM users WHERE id = @operator_id AND status = 1 AND deleted_at IS NULL) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '请先创建管理员账号并设置 @operator_id';
    END IF;
END//
DELIMITER ;
CALL polaris_check_first_admin();
DROP PROCEDURE polaris_check_first_admin;
START TRANSACTION;
INSERT INTO roles (name, entity, description, system_admin)
SELECT '系统管理员', 'admin', '系统管理与权限配置', 1
FROM (SELECT COUNT(*) AS total FROM roles WHERE system_admin = 1 AND deleted_at IS NULL) admins
WHERE admins.total = 0;
SET @admin_role_id = (SELECT id FROM roles WHERE system_admin = 1 AND deleted_at IS NULL);
INSERT INTO user_role_relations (user_id, role_id, create_by)
SELECT id, @admin_role_id, @operator_id FROM users
WHERE id = @operator_id AND status = 1 AND deleted_at IS NULL
ON DUPLICATE KEY UPDATE create_by = user_role_relations.create_by;

SOURCE dev/system-resources.sql
COMMIT;
