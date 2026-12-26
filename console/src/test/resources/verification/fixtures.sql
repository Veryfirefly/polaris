-- 仅在全新、隔离的集成测试库中执行。密码占位符不能用于登录。
USE polaris;
INSERT INTO sys_user (id, account, nickname, password) VALUES
    (1, 'testadmin', 'TestAdmin', 'placeholder'),
    (2, 'testuser', 'TestUser', 'placeholder'),
    (3, 'firstuser', 'First', 'placeholder'),
    (4, 'otheruser', 'Other', 'placeholder');
SET @operator_id = 1;
SOURCE dev/data.sql
INSERT INTO sys_user_role_relation (user_id, role_id, create_by)
SELECT 2, id, 1 FROM sys_role WHERE system_admin = 1;
