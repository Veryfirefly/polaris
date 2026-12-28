CREATE DATABASE IF NOT EXISTS polaris;

USE polaris;

CREATE TABLE IF NOT EXISTS sys_tenant
(
    id           BIGINT        NOT NULL COMMENT '租户id',
    name         VARBINARY(64) NOT NULL COMMENT '租户名称',
    description  VARBINARY(1024)        DEFAULT NULL COMMENT '租户描述',
    status       TINYINT                DEFAULT 0 COMMENT '租户状态, 0: disable, 1: enable',
    logo_path    VARCHAR(512)           DEFAULT NULL COMMENT '租户logo图标路径',
    address      VARCHAR(128)           DEFAULT NULL COMMENT '联系地址',
    contact_info VARCHAR(64)            DEFAULT NULL COMMENT '联系方式',
    create_time  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 DEFAULT COLLATE utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS sys_user
(
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '用户id',
    session_version BIGINT NOT NULL DEFAULT 0 COMMENT '会话版本',
    account     VARCHAR(64) NOT NULL COMMENT '用户登录账号',
    password    VARCHAR(64) NOT NULL COMMENT '用户密码',
    nickname    VARBINARY(64) NOT NULL COMMENT '用户昵称',
    status      TINYINT     NOT NULL DEFAULT 1 COMMENT '用户状态, 0:disable, 1: enable',
    email       VARCHAR(32)          DEFAULT NULL COMMENT '用户邮箱, 用于发送验证邮件',
    phone       VARCHAR(16)          DEFAULT NULL COMMENT '用户手机号, 预备参数, 防止后面接入sms',
    address     VARCHAR(128)         DEFAULT NULL COMMENT '联系地址',
    avatar_path VARCHAR(512)         DEFAULT NULL COMMENT '头像地址',
    tenant_id   BIGINT      DEFAULT NULL COMMENT '关联租户id(多租户未接入前可为空)',
    create_by  BIGINT      DEFAULT NULL COMMENT '由谁创建的用户',
    create_time TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by   BIGINT      DEFAULT NULL COMMENT '由谁更改的用户',
    update_time TIMESTAMP            DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted_at DATETIME(6) DEFAULT NULL COMMENT '逻辑删除时间',
    deleted_by BIGINT DEFAULT NULL COMMENT '删除人',
    active_key TINYINT GENERATED ALWAYS AS (IF(deleted_at IS NULL, 1, NULL)) STORED,
    PRIMARY KEY (id),
    UNIQUE KEY uk_account (account, active_key),
    UNIQUE KEY uk_email (email, active_key),
    KEY union_key(account, nickname, create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 DEFAULT COLLATE utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS sys_role
(
    id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '角色id',
    name        VARBINARY(32) NOT NULL COMMENT '角色权限名称',
    entity      VARCHAR(16)   NOT NULL COMMENT '角色权限实体',
    description VARBINARY(64)          DEFAULT NULL COMMENT '角色权限描述',
    status      TINYINT       NOT NULL DEFAULT 1 COMMENT '角色状态, 0: disable, 1: enable',
    tenant_id   BIGINT        DEFAULT NULL COMMENT '租户id(多租户未接入前可为空)',
    create_by   BIGINT        DEFAULT NULL COMMENT '由谁创建的角色',
    create_time TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by   BIGINT        DEFAULT NULL COMMENT '由谁更改的角色',
    update_time TIMESTAMP              DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    system_admin TINYINT NOT NULL DEFAULT 0,
    deleted_at DATETIME(6) DEFAULT NULL COMMENT '逻辑删除时间',
    deleted_by BIGINT DEFAULT NULL COMMENT '删除人',
    admin_key TINYINT GENERATED ALWAYS AS (IF(system_admin = 1 AND deleted_at IS NULL, 1, NULL)) STORED,
    active_key TINYINT GENERATED ALWAYS AS (IF(deleted_at IS NULL, 1, NULL)) STORED,
    PRIMARY KEY (id),
    UNIQUE KEY uk_entity (entity, active_key),
    UNIQUE KEY uk_system_admin (admin_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 DEFAULT COLLATE utf8mb4_general_ci COMMENT '角色表';

CREATE TABLE IF NOT EXISTS sys_menu
(
    id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '资源id',
    parent_id       BIGINT                 DEFAULT 0 COMMENT '父级菜单id, 0为顶级菜单',
    name            VARBINARY(64) DEFAULT NULL COMMENT '前端路由菜单唯一标识符, 若component未设置, 则会通过name获取前端组件',
    path            VARCHAR(128)           DEFAULT NULL COMMENT '前端路径',
    component       VARCHAR(128)           DEFAULT NULL COMMENT '菜单组件',
    redirect        VARCHAR(128)           DEFAULT NULL COMMENT '跳转路径',
    type            TINYINT                DEFAULT 0 NOT NULL COMMENT '菜单类型 0: 目录, 1: 菜单, 2: 接口',
    sort            INT                    DEFAULT 0 COMMENT '菜单排序',
    icon_path       VARCHAR(128)           DEFAULT NULL COMMENT '菜单图标路径',
    title           VARCHAR(64)            DEFAULT NULL COMMENT '菜单名称',
    cacheable       TINYINT                DEFAULT 0 CHECK ( cacheable IN (0, 1) ) COMMENT '是否缓存, 0: 否, 1: 是',
    hidden          TINYINT                DEFAULT 0 CHECK ( hidden IN (0, 1) ) COMMENT '是否隐藏菜单, 0: 否, 1: 是',
    hide_header     TINYINT                DEFAULT 0 CHECK ( hide_header IN (0, 1) ) COMMENT '隐藏菜单栏, 0: 否, 1: 是',
    hide_children_in_menu TINYINT          DEFAULT 0 CHECK ( hide_children_in_menu IN (0, 1) ) COMMENT '强制菜单显示为Item而不是SubItem(配合 meta.hidden), 0: 否, 1: 是',
    url             VARCHAR(128)           DEFAULT NULL COMMENT '接口路径',
    method          VARCHAR(8)             DEFAULT NULL COMMENT 'http请求方法, 与url共同组成支持restful请求',
    permission_id   BIGINT                 DEFAULT NULL COMMENT '接口或外链菜单直接关联的权限',
    target          VARCHAR(16)            DEFAULT NULL COMMENT 'html a标签target参数',
    remark          VARCHAR(128)           DEFAULT NULL COMMENT '备注',
    create_time     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     TIMESTAMP              DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    builtin TINYINT NOT NULL DEFAULT 0,
    deleted_at DATETIME(6) DEFAULT NULL COMMENT '逻辑删除时间',
    deleted_by BIGINT DEFAULT NULL COMMENT '删除人',
    active_key TINYINT GENERATED ALWAYS AS (IF(deleted_at IS NULL, 1, NULL)) STORED,
    PRIMARY KEY (id),
    UNIQUE KEY uk_name (name, active_key),
    UNIQUE KEY uk_route (path, active_key),
    UNIQUE KEY uk_endpoint (method, url, active_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 DEFAULT COLLATE utf8mb4_general_ci COMMENT '菜单表';

CREATE TABLE IF NOT EXISTS sys_permission
(
    id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '权限id',
    name        VARBINARY(64) NOT NULL COMMENT '权限名称',
    code        VARCHAR(32)   NOT NULL COMMENT '权限实体',
    status      TINYINT       NOT NULL DEFAULT 1 COMMENT '权限状态, 0: 禁用, 1: 开启',
    description VARBINARY(128)         DEFAULT '' COMMENT '权限功能描述',
    create_time TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time TIMESTAMP              DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    builtin TINYINT NOT NULL DEFAULT 0,
    deleted_at DATETIME(6) DEFAULT NULL COMMENT '逻辑删除时间',
    deleted_by BIGINT DEFAULT NULL COMMENT '删除人',
    active_key TINYINT GENERATED ALWAYS AS (IF(deleted_at IS NULL, 1, NULL)) STORED,
    PRIMARY KEY (id),
    UNIQUE KEY uk_code (code, active_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 DEFAULT COLLATE utf8mb4_general_ci COMMENT '权限表';

CREATE TABLE IF NOT EXISTS sys_tenant_menu_config
(
    tenant_id BIGINT  NOT NULL COMMENT '租户id',
    menu_id   BIGINT  NOT NULL COMMENT '菜单id',
    status    TINYINT NOT NULL DEFAULT 1 COMMENT '租户菜单配置表状态, 0: 禁用, 1: 启用',
    PRIMARY KEY (tenant_id, menu_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '租户菜单配置表';

CREATE TABLE IF NOT EXISTS sys_user_role_relation
(
    user_id     BIGINT    NOT NULL COMMENT '用户id',
    role_id     BIGINT    NOT NULL COMMENT '角色id',
    create_by   BIGINT    DEFAULT NULL COMMENT '由谁创建的关联',
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    id BIGINT NOT NULL AUTO_INCREMENT,
    deleted_at DATETIME(6) DEFAULT NULL COMMENT '逻辑删除时间',
    deleted_by BIGINT DEFAULT NULL COMMENT '删除人',
    active_key TINYINT GENERATED ALWAYS AS (IF(deleted_at IS NULL, 1, NULL)) STORED,
    PRIMARY KEY (id),
    UNIQUE KEY uk_active (user_id, role_id, active_key),
    KEY idx_reverse (role_id, active_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '用户角色表关联';

CREATE TABLE IF NOT EXISTS sys_role_menu_relation
(
    role_id     BIGINT    NOT NULL COMMENT '角色id',
    menu_id     BIGINT    NOT NULL COMMENT '菜单id',
    create_by   BIGINT    DEFAULT NULL COMMENT '由谁创建的关联',
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    id BIGINT NOT NULL AUTO_INCREMENT,
    deleted_at DATETIME(6) DEFAULT NULL COMMENT '逻辑删除时间',
    deleted_by BIGINT DEFAULT NULL COMMENT '删除人',
    active_key TINYINT GENERATED ALWAYS AS (IF(deleted_at IS NULL, 1, NULL)) STORED,
    PRIMARY KEY (id),
    UNIQUE KEY uk_active (role_id, menu_id, active_key),
    KEY idx_reverse (menu_id, active_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '角色菜单表关联';

CREATE TABLE IF NOT EXISTS sys_role_permission_relation
(
    role_id       BIGINT    NOT NULL COMMENT '角色id',
    permission_id BIGINT    NOT NULL COMMENT '权限id',
    create_by     BIGINT    DEFAULT NULL COMMENT '由谁创建的关联',
    create_time   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    id BIGINT NOT NULL AUTO_INCREMENT,
    deleted_at DATETIME(6) DEFAULT NULL COMMENT '逻辑删除时间',
    deleted_by BIGINT DEFAULT NULL COMMENT '删除人',
    active_key TINYINT GENERATED ALWAYS AS (IF(deleted_at IS NULL, 1, NULL)) STORED,
    PRIMARY KEY (id),
    UNIQUE KEY uk_active (role_id, permission_id, active_key),
    KEY idx_reverse (permission_id, active_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '角色权限表关联';

CREATE TABLE IF NOT EXISTS sys_permission_dependency
(
    permission_id BIGINT NOT NULL,
    required_id BIGINT NOT NULL,
    create_by BIGINT DEFAULT NULL,
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id BIGINT NOT NULL AUTO_INCREMENT,
    deleted_at DATETIME(6) DEFAULT NULL COMMENT '逻辑删除时间',
    deleted_by BIGINT DEFAULT NULL COMMENT '删除人',
    active_key TINYINT GENERATED ALWAYS AS (IF(deleted_at IS NULL, 1, NULL)) STORED,
    PRIMARY KEY (id),
    UNIQUE KEY uk_active (permission_id, required_id, active_key),
    KEY idx_reverse (required_id, active_key),
    CHECK (permission_id <> required_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '权限依赖历史';

CREATE TABLE IF NOT EXISTS audit_user_login_history (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT DEFAULT NULL,
    account VARCHAR(128) NOT NULL,
    event_id CHAR(36) NOT NULL,
    request_id CHAR(36) NOT NULL,
    operator_id BIGINT DEFAULT NULL,
    result VARCHAR(24) NOT NULL,
    failure_reason VARCHAR(64) DEFAULT NULL,
    user_agent VARCHAR(512) DEFAULT NULL,
    device_type VARCHAR(16) NOT NULL DEFAULT 'UNKNOWN',
    district VARCHAR(64) DEFAULT NULL,
    event_type VARCHAR(24) NOT NULL,
    os VARCHAR(64), os_version VARCHAR(64), platform VARCHAR(64),
    browser VARCHAR(64), browser_version VARCHAR(64), engine VARCHAR(64), engine_version VARCHAR(64),
    ip_addr VARCHAR(64), country VARCHAR(64), province VARCHAR(64), city VARCHAR(64), isp VARCHAR(64),
    create_time TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE KEY uk_event (event_id),
    KEY idx_request (request_id),
    KEY idx_user_time (user_id, create_time),
    KEY idx_ip_time (ip_addr, create_time),
    KEY idx_result_time (result, create_time),
    KEY idx_time (create_time, id),
    KEY idx_event_time (event_type, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户登录和登出历史';

CREATE TABLE IF NOT EXISTS audit_user_operation (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT DEFAULT NULL,
    account VARCHAR(128) NOT NULL,
    event_id CHAR(36) NOT NULL,
    request_id CHAR(36) NOT NULL,
    operator_id BIGINT DEFAULT NULL,
    result VARCHAR(24) NOT NULL,
    failure_reason VARCHAR(64) DEFAULT NULL,
    user_agent VARCHAR(512) DEFAULT NULL,
    device_type VARCHAR(16) NOT NULL DEFAULT 'UNKNOWN',
    district VARCHAR(64) DEFAULT NULL,
    nickname VARBINARY(128) DEFAULT NULL,
    target_id BIGINT DEFAULT NULL,
    operation_name VARCHAR(128) NOT NULL,
    permission_code VARCHAR(32) DEFAULT NULL,
    url VARCHAR(512) NOT NULL,
    req_method VARCHAR(32) NOT NULL,
    parameter TEXT DEFAULT NULL,
    response TEXT DEFAULT NULL,
    changes TEXT DEFAULT NULL,
    session_state VARCHAR(16) DEFAULT NULL,
    geo_location VARCHAR(64) DEFAULT NULL COMMENT '历史地址',
    legacy_payload TINYINT NOT NULL DEFAULT 0 COMMENT '迁入的旧请求与响应仅离线留存',
    os VARCHAR(64), os_version VARCHAR(64), platform VARCHAR(64),
    browser VARCHAR(64), browser_version VARCHAR(64), engine VARCHAR(64), engine_version VARCHAR(64),
    ip_addr VARCHAR(64), country VARCHAR(64), province VARCHAR(64), city VARCHAR(64), isp VARCHAR(64),
    create_time TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE KEY uk_event (event_id),
    KEY idx_request (request_id),
    KEY idx_user_time (user_id, create_time),
    KEY idx_ip_time (ip_addr, create_time),
    KEY idx_result_time (result, create_time),
    KEY idx_time (create_time, id),
    KEY idx_operation_time (operation_name, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户操作审计';

CREATE TABLE IF NOT EXISTS infra_audit_task (
    id CHAR(36) PRIMARY KEY COMMENT '审计事件唯一标识',
    payload JSON DEFAULT NULL COMMENT '仅保留脱敏数据，成功即清空',
    state VARCHAR(12) NOT NULL DEFAULT 'PENDING',
    failures INT NOT NULL DEFAULT 0,
    next_attempt_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    claim_id CHAR(36) DEFAULT NULL,
    last_error VARCHAR(128) DEFAULT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    KEY idx_audit_due (state, next_attempt_at),
    KEY idx_audit_retention (state, updated_at),
    CHECK (state IN ('PENDING','RUNNING','DONE','FAILED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='异步审计任务';

CREATE TABLE IF NOT EXISTS infra_cleanup_task (
    id CHAR(36) NOT NULL,
    kind VARCHAR(16) NOT NULL,
    target_id BIGINT NOT NULL,
    session_version BIGINT DEFAULT NULL,
    state VARCHAR(12) NOT NULL DEFAULT 'PENDING',
    failures INT NOT NULL DEFAULT 0,
    next_attempt_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    claim_id CHAR(36) DEFAULT NULL,
    last_error VARCHAR(128) DEFAULT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_cleanup_due (state, next_attempt_at),
    CONSTRAINT chk_cleanup_kind CHECK (kind IN ('SESSION','ROLE','PERMISSION')),
    CONSTRAINT chk_cleanup_state CHECK (state IN ('PENDING','RUNNING','DONE','FAILED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='事务提交后的会话和缓存清理任务';
SOURCE dev/products-schema.sql
SOURCE dev/procurement-schema.sql
SOURCE dev/inventory-schema.sql
SOURCE dev/products-v2-schema.sql
