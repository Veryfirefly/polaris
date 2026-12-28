-- 仅供全新安装。以仓库根目录为工作目录，使用 mysql 客户端加载本文件。
-- 首位管理员账号由部署人员创建，显式设置 @operator_id 为该用户 ID。不预置口令。
USE polaris;
DELIMITER //
CREATE PROCEDURE polaris_check_first_admin()
BEGIN
    IF NOT EXISTS (SELECT 1 FROM sys_user WHERE id = @operator_id AND status = 1 AND deleted_at IS NULL) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '请先创建管理员账号并设置 @operator_id';
    END IF;
END//
DELIMITER ;
CALL polaris_check_first_admin();
DROP PROCEDURE polaris_check_first_admin;
START TRANSACTION;
INSERT INTO sys_role (name, entity, description, system_admin)
SELECT '系统管理员', 'admin', '系统管理与权限配置', 1
FROM (SELECT COUNT(*) AS total FROM sys_role WHERE system_admin = 1 AND deleted_at IS NULL) admins
WHERE admins.total = 0;
SET @admin_role_id = (SELECT id FROM sys_role WHERE system_admin = 1 AND deleted_at IS NULL);
INSERT INTO sys_user_role_relation (user_id, role_id, create_by)
SELECT id, @admin_role_id, @operator_id FROM sys_user
WHERE id = @operator_id AND status = 1 AND deleted_at IS NULL
ON DUPLICATE KEY UPDATE create_by = sys_user_role_relation.create_by;

SOURCE dev/system-resources.sql
SOURCE dev/audit-resources.sql
SOURCE dev/products-resources.sql
SOURCE dev/procurement-resources.sql
SOURCE dev/inventory-resources.sql
SOURCE dev/products-v2-resources.sql
COMMIT;
