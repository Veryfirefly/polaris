-- 在项目根目录用 mysql 客户端选择目标库并设置 @operator_id。此脚本不清理业务数据。
SET @admin_role_id=(SELECT id FROM sys_role WHERE system_admin=1 AND deleted_at IS NULL AND status=1);
DELIMITER //
CREATE PROCEDURE polaris_check_product_profiles()
BEGIN
 IF NOT EXISTS(SELECT 1 FROM sys_user u JOIN sys_user_role_relation r ON u.id=r.user_id
 WHERE u.id=@operator_id AND u.deleted_at IS NULL AND u.status=1 AND r.role_id=@admin_role_id AND r.deleted_at IS NULL)
 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='请指定有效系统管理员'; END IF;
 IF EXISTS(SELECT 1 FROM biz_prd_spu) OR EXISTS(SELECT 1 FROM biz_inv_operation) OR EXISTS(SELECT 1 FROM biz_pur_order)
 OR EXISTS(SELECT 1 FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='biz_prd_profile')
 OR NOT EXISTS(SELECT 1 FROM sys_menu WHERE name='BusinessProductPage' AND deleted_at IS NULL)
 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='仅适用于已完成007且尚无商品交易数据的库，请核对目标库和备份'; END IF;
END//
DELIMITER ;
CALL polaris_check_product_profiles();
DROP PROCEDURE polaris_check_product_profiles;
SOURCE dev/products-v2-schema.sql
START TRANSACTION;
SOURCE dev/products-v2-resources.sql
-- 授权和缓存失效请求一起提交，启动后由现有工作线程处理，不清空 Redis 会话。
INSERT INTO infra_cleanup_task(id,kind,target_id) VALUES(UUID(),'ROLE',@admin_role_id);
INSERT INTO infra_cleanup_task(id,kind,target_id)
SELECT UUID(),'PERMISSION',id FROM sys_permission
WHERE code IN ('biz:product:edit','biz:product:group') AND deleted_at IS NULL;
COMMIT;
