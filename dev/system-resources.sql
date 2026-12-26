-- 初始化和升级复用的内置定义。仅在已确认系统管理员角色后调用。
INSERT INTO sys_permission (name, code, status, builtin) VALUES
    ('查询用户', 'system:user:query', 1, 1),
    ('新增用户', 'system:user:create', 1, 1),
    ('修改用户', 'system:user:update', 1, 1),
    ('用户状态管理', 'system:user:status', 1, 1),
    ('删除用户', 'system:user:delete', 1, 1),
    ('查询角色', 'system:role:query', 1, 1),
    ('新增角色', 'system:role:create', 1, 1),
    ('修改角色', 'system:role:update', 1, 1),
    ('角色状态管理', 'system:role:status', 1, 1),
    ('删除角色', 'system:role:delete', 1, 1),
    ('查询菜单', 'system:menu:query', 1, 1),
    ('新增菜单', 'system:menu:create', 1, 1),
    ('修改菜单', 'system:menu:update', 1, 1),
    ('删除菜单', 'system:menu:delete', 1, 1),
    ('分配权限', 'system:permission:assign', 1, 1),
    ('维护权限定义', 'system:permission:manage', 1, 1)
ON DUPLICATE KEY UPDATE builtin = 1;

INSERT INTO sys_menu (parent_id, name, path, redirect, type, sort, icon_path, title, builtin)
VALUES (0, 'System', '/system', '/system/user', 0, 2, 'setting', '系统管理', 1)
ON DUPLICATE KEY UPDATE builtin = 1;
SET @system_id = (SELECT id FROM sys_menu WHERE name = 'System' AND deleted_at IS NULL);

INSERT INTO sys_menu (parent_id, name, path, component, type, sort, icon_path, title, builtin) VALUES
    (@system_id, 'SystemUser', '/system/user', 'system/user/index', 1, 1, 'user', '用户管理', 1),
    (@system_id, 'SystemRole', '/system/role', 'system/role/index', 1, 2, 'team', '角色管理', 1),
    (@system_id, 'SystemMenu', '/system/menu', 'system/menu/index', 1, 4, 'cluster', '菜单管理', 1),
    (@system_id, 'SystemPermission', '/system/permission', 'system/permission/index', 1, 3, 'safety', '权限分配', 1)
ON DUPLICATE KEY UPDATE builtin = 1, sort = VALUES(sort);

CREATE TEMPORARY TABLE polaris_endpoints (
    parent VARCHAR(64), name VARCHAR(64), title VARCHAR(64), method VARCHAR(8),
    url VARCHAR(128), code VARCHAR(32), sort INT
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;
INSERT INTO polaris_endpoints VALUES
    ('SystemUser', 'ApiSystemUsersList', '用户列表', 'GET', '/api/system/users', 'system:user:query', 1),
    ('SystemUser', 'ApiSystemUsersDetail', '用户详情', 'GET', '/api/system/users/{userId}', 'system:user:query', 2),
    ('SystemUser', 'ApiSystemUsersCreate', '新增用户', 'POST', '/api/system/users', 'system:user:create', 3),
    ('SystemUser', 'ApiSystemUsersUpdate', '修改用户', 'PUT', '/api/system/users/{userId}', 'system:user:update', 4),
    ('SystemUser', 'ApiSystemUsersStatus', '冻结或解冻用户', 'PUT', '/api/system/users/{userId}/status', 'system:user:status', 5),
    ('SystemUser', 'ApiSystemUsersDelete', '删除用户', 'DELETE', '/api/system/users/{userId}', 'system:user:delete', 6),
    ('SystemRole', 'ApiSystemRolesList', '角色列表', 'GET', '/api/system/roles', 'system:role:query', 7),
    ('SystemRole', 'ApiSystemRolesAll', '全部角色', 'GET', '/api/system/roles/all', 'system:role:query', 8),
    ('SystemRole', 'ApiSystemRolesDetail', '角色详情', 'GET', '/api/system/roles/{roleId}', 'system:role:query', 9),
    ('SystemRole', 'ApiSystemRolesCreate', '新增角色', 'POST', '/api/system/roles', 'system:role:create', 10),
    ('SystemRole', 'ApiSystemRolesUpdate', '修改角色', 'PUT', '/api/system/roles/{roleId}', 'system:role:update', 11),
    ('SystemRole', 'ApiSystemRolesStatus', '启用或禁用角色', 'PUT', '/api/system/roles/{roleId}/status', 'system:role:status', 12),
    ('SystemRole', 'ApiSystemRolesDelete', '删除角色', 'DELETE', '/api/system/roles/{roleId}', 'system:role:delete', 13),
    ('SystemMenu', 'ApiSystemMenusList', '菜单列表', 'GET', '/api/system/menus', 'system:menu:query', 14),
    ('SystemMenu', 'ApiSystemMenusCreate', '新增菜单', 'POST', '/api/system/menus', 'system:menu:create', 15),
    ('SystemMenu', 'ApiSystemMenusUpdate', '编辑菜单', 'PUT', '/api/system/menus/{id}', 'system:menu:update', 16),
    ('SystemMenu', 'ApiSystemMenusDelete', '删除菜单', 'DELETE', '/api/system/menus/{id}', 'system:menu:delete', 17),
    ('SystemPermission', 'ApiSystemPermissions', '权限列表', 'GET', '/api/system/permissions', 'system:permission:assign', 18),
    ('SystemPermission', 'ApiSystemRolesPermissions', '保存角色授权', 'PUT', '/api/system/roles/{roleId}/permissions', 'system:permission:assign', 19),
    ('SystemMenu', 'ApiSystemPermissionsCreate', '新增权限', 'POST', '/api/system/permissions', 'system:permission:manage', 20),
    ('SystemMenu', 'ApiSystemPermissionsPreview', '预览授权影响', 'POST', '/api/system/permissions/{id}/preview', 'system:permission:manage', 21),
    ('SystemMenu', 'ApiSystemPermissionsUpdate', '修改权限', 'PUT', '/api/system/permissions/{id}', 'system:permission:manage', 22),
    ('SystemMenu', 'ApiSystemPermissionsDelete', '删除权限', 'DELETE', '/api/system/permissions/{id}', 'system:permission:manage', 23);

INSERT INTO sys_menu (parent_id, name, title, type, method, url, permission_id, sort, builtin)
SELECT m.id, e.name, e.title, 2, e.method, e.url, p.id, e.sort, 1
FROM polaris_endpoints e
JOIN sys_menu m ON m.name = e.parent AND m.deleted_at IS NULL
JOIN sys_permission p ON p.code = e.code AND p.deleted_at IS NULL
ON DUPLICATE KEY UPDATE parent_id = VALUES(parent_id), url = VALUES(url), method = VALUES(method),
    permission_id = VALUES(permission_id), builtin = 1, sort = VALUES(sort);
DROP TEMPORARY TABLE polaris_endpoints;

CREATE TEMPORARY TABLE polaris_required (code VARCHAR(32), dependency VARCHAR(32))
    DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;
INSERT INTO polaris_required VALUES
    ('system:user:create', 'system:user:query'),
    ('system:user:create', 'system:role:query'),
    ('system:user:update', 'system:user:query'),
    ('system:user:update', 'system:role:query'),
    ('system:user:status', 'system:user:query'),
    ('system:user:delete', 'system:user:query'),
    ('system:role:create', 'system:role:query'),
    ('system:role:update', 'system:role:query'),
    ('system:role:status', 'system:role:query'),
    ('system:role:delete', 'system:role:query'),
    ('system:menu:create', 'system:menu:query'),
    ('system:menu:update', 'system:menu:query'),
    ('system:menu:delete', 'system:menu:query'),
    ('system:permission:assign', 'system:role:query'),
    ('system:permission:manage', 'system:menu:query');
INSERT INTO sys_permission_dependency (permission_id, required_id, create_by)
SELECT p.id, d.id, @operator_id
FROM polaris_required r
JOIN sys_permission p ON p.code = r.code AND p.deleted_at IS NULL
JOIN sys_permission d ON d.code = r.dependency AND d.deleted_at IS NULL
ON DUPLICATE KEY UPDATE create_by = sys_permission_dependency.create_by;
DROP TEMPORARY TABLE polaris_required;

INSERT INTO sys_role_permission_relation (role_id, permission_id, create_by)
SELECT @admin_role_id, p.id, @operator_id FROM sys_permission p
WHERE p.deleted_at IS NULL AND p.builtin = 1
ON DUPLICATE KEY UPDATE create_by = sys_role_permission_relation.create_by;
