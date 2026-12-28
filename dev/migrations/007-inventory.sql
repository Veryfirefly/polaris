-- 需先完成 006-procurement.sql，设置 @operator_id，从项目根目录以 mysql 客户端运行。
SET @admin_role_id = (SELECT id FROM sys_role WHERE system_admin=1 AND deleted_at IS NULL AND status=1);
DELIMITER //
CREATE PROCEDURE polaris_check_inventory()
BEGIN
    IF @admin_role_id IS NULL OR NOT EXISTS (
        SELECT 1 FROM sys_user u JOIN sys_user_role_relation r ON u.id=r.user_id
        WHERE u.id=@operator_id AND u.status=1 AND u.deleted_at IS NULL
          AND r.role_id=@admin_role_id AND r.deleted_at IS NULL
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='请选择有效的系统管理员作为 @operator_id';
    END IF;
END//
DELIMITER ;
CALL polaris_check_inventory();
DROP PROCEDURE polaris_check_inventory;
SOURCE dev/inventory-schema.sql
START TRANSACTION;
SOURCE dev/inventory-resources.sql
COMMIT;
