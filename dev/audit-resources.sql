-- 初始化和 004 升级共用。仅给系统管理员添加审计权限。
INSERT INTO sys_permission (name, code, builtin) VALUES
    ('查询登录日志','audit:login:query',1), ('登录日志详情','audit:login:detail',1),
    ('查询操作日志','audit:operation:query',1), ('操作日志详情','audit:operation:detail',1)
ON DUPLICATE KEY UPDATE builtin = 1;

INSERT INTO sys_menu (parent_id, name, path, component, type, sort, icon_path, title, builtin) VALUES
    (@system_id, 'SystemAuditLogin', '/system/audit/login', 'system/audit/login', 1, 5, 'login', '登录日志', 1),
    (@system_id, 'SystemAuditOperation', '/system/audit/operation', 'system/audit/operation', 1, 6, 'file-search', '操作日志', 1)
ON DUPLICATE KEY UPDATE builtin = 1;

INSERT INTO sys_menu (parent_id, name, title, type, method, url, permission_id, sort, builtin)
SELECT m.id, a.name, a.title, 2, 'GET', a.url, p.id, a.sort, 1
FROM (
    SELECT 'SystemAuditLogin' parent, 'ApiSystemAuditLogins' name, '登录日志列表' title,
        '/api/system/audit/logins' url, 'audit:login:query' code, 1 sort
    UNION ALL SELECT 'SystemAuditLogin','ApiSystemAuditLoginDetail','登录日志详情',
        '/api/system/audit/logins/{id}','audit:login:detail',2
    UNION ALL SELECT 'SystemAuditOperation','ApiSystemAuditOperations','操作日志列表',
        '/api/system/audit/operations','audit:operation:query',1
    UNION ALL SELECT 'SystemAuditOperation','ApiSystemAuditOperationDetail','操作日志详情',
        '/api/system/audit/operations/{id}','audit:operation:detail',2
) a JOIN sys_menu m ON m.name = a.parent AND m.deleted_at IS NULL
JOIN sys_permission p ON p.code = CONVERT(a.code USING utf8mb4) COLLATE utf8mb4_general_ci AND p.deleted_at IS NULL
ON DUPLICATE KEY UPDATE builtin = 1;

INSERT INTO sys_permission_dependency (permission_id, required_id, create_by)
SELECT p.id, q.id, @operator_id FROM sys_permission p
JOIN sys_permission q ON q.code = REPLACE(p.code, ':detail', ':query') AND q.deleted_at IS NULL
WHERE p.code IN ('audit:login:detail', 'audit:operation:detail') AND p.deleted_at IS NULL
ON DUPLICATE KEY UPDATE create_by = sys_permission_dependency.create_by;

INSERT INTO sys_role_permission_relation (role_id, permission_id, create_by)
SELECT @admin_role_id, id, @operator_id FROM sys_permission
WHERE code IN ('audit:login:query', 'audit:login:detail','audit:operation:query','audit:operation:detail')
    AND deleted_at IS NULL
ON DUPLICATE KEY UPDATE create_by = sys_role_permission_relation.create_by;
