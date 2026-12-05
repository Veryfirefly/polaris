-- =====================================================================
-- Polaris 系统管理演示数据
--   * 权限定义: 用户管理 / 角色管理 / 权限分配
--   * 接口权限(菜单类型2): 供 DatabaseDecisionAuthorizationManager 匹配
--   * 前端菜单(类型0/1): 供动态路由生成
--   * 授权关系: 默认授予系统管理员角色(id=1)
-- 说明: 开发库初始化脚本, 重复执行幂等.
--       直接执行 SQL 不会触发应用内的缓存失效, 执行后请运行
--       dev/flush-polaris-cache.ps1 清理 Redis 中的 polaris:* 缓存键.
-- =====================================================================
USE polaris;

-- 权限定义
INSERT INTO permissions (id, name, code, status, description) VALUES
    (3, '用户管理', 'system:user:manage', 1, '系统管理-用户管理'),
    (4, '角色管理', 'system:role:manage', 1, '系统管理-角色管理'),
    (5, '权限分配', 'system:permission:assign', 1, '系统管理-角色权限分配')
ON DUPLICATE KEY UPDATE name = VALUES(name), code = VALUES(code), status = VALUES(status), description = VALUES(description);

-- 接口权限(菜单类型 2 = API)
INSERT INTO menus (id, parent_id, name, type, url, method, permission_id, title, sort) VALUES
    (9003, 0, 'ApiSystemUsersList',     2, '/api/system/users',       'GET',    3, '系统-用户列表', 0),
    (9004, 0, 'ApiSystemUsersCreate',   2, '/api/system/users',       'POST',   3, '系统-创建用户', 0),
    (9005, 0, 'ApiSystemUsersDetail',   2, '/api/system/users/**',    'GET',    3, '系统-用户详情', 0),
    (9006, 0, 'ApiSystemUsersUpdate',   2, '/api/system/users/**',    'PUT',    3, '系统-修改用户', 0),
    (9007, 0, 'ApiSystemUsersDelete',   2, '/api/system/users/**',    'DELETE', 3, '系统-删除用户', 0),
    (9008, 0, 'ApiSystemRolesList',     2, '/api/system/roles',       'GET',    4, '系统-角色列表', 0),
    (9009, 0, 'ApiSystemRolesDetail',   2, '/api/system/roles/**',    'GET',    4, '系统-角色详情', 0),
    (9010, 0, 'ApiSystemRolesCreate',   2, '/api/system/roles',       'POST',   4, '系统-创建角色', 0),
    (9011, 0, 'ApiSystemRolesUpdate',   2, '/api/system/roles/**',    'PUT',    4, '系统-修改角色', 0),
    (9012, 0, 'ApiSystemRolesDelete',   2, '/api/system/roles/**',    'DELETE', 4, '系统-删除角色', 0),
    (9013, 0, 'ApiSystemPermissions',   2, '/api/system/permissions', 'GET',    5, '系统-权限列表', 0)
ON DUPLICATE KEY UPDATE name = VALUES(name), url = VALUES(url), method = VALUES(method),
                        permission_id = VALUES(permission_id), title = VALUES(title), type = VALUES(type);

-- 前端菜单(类型 0 = 目录, 1 = 菜单)
INSERT INTO menus (id, parent_id, name, path, component, redirect, type, sort, icon_path, title,
                   cacheable, hidden, hide_header, hide_children_in_menu)
VALUES (3, 0, 'System',            '/system',             NULL,                     '/system/user', 0, 2, 'setting', '系统管理', 0, 0, 0, 0),
       (4, 3, 'SystemUser',        '/system/user',        'system/user/index',       NULL,          1, 1, 'user',    '用户管理', 1, 0, 0, 0),
       (5, 3, 'SystemRole',        '/system/role',        'system/role/index',       NULL,          1, 2, 'team',    '角色管理', 1, 0, 0, 0),
       (6, 3, 'SystemPermission',  '/system/permission',  'system/permission/index', NULL,          1, 3, 'safety',  '权限分配', 1, 0, 0, 0)
ON DUPLICATE KEY UPDATE name = VALUES(name), path = VALUES(path), component = VALUES(component),
                        redirect = VALUES(redirect), title = VALUES(title), sort = VALUES(sort), type = VALUES(type);

-- 授予系统管理员角色(id=1)
INSERT IGNORE INTO role_permission_relations (role_id, permission_id, create_by) VALUES (1, 3, 1), (1, 4, 1), (1, 5, 1);
INSERT IGNORE INTO role_menu_relations (role_id, menu_id, create_by) VALUES (1, 3, 1), (1, 4, 1), (1, 5, 1), (1, 6, 1);
