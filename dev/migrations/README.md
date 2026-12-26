# 菜单、授权、会话与审计升级

适用于 MySQL 8。升级前备份并验证恢复，暂停旧版应用的全部写入。先在隔离的数据库副本验证。脚本指向 `polaris`，从仓库根目录使用支持 SOURCE 的 mysql 客户端，按批处理模式遇错即停，禁止使用 --force。

## 先识别旧库版本

- 已有 `permissions`、`role_permission_relations` 和 `menus.permission_id` 的基线库直接执行 001，跳过 000。
- 仅有 `menus.permission`、`menus.order`、`hidden_header`、`hidden_children` 的早期库，确认菜单检查约束 `menus_chk_2`、`menus_chk_4` 分别对应这两个隐藏字段。先完成以下管理员和备份核对，设置两个会话变量并执行 `000-legacy-menu-permissions.sql`，再在同一会话执行 001。若结构不符，先人工核对，不能套用此路径。
- 000 按原接口授权关系提取权限，保留原有权限码、启停状态和关联时间。旧接口共用权限码时需人工核对，避免合并授权导致提权。旧 `/system` 和 `/system/user` 就地复用，原名为 `index` 的目录改用 `LegacyIndex` 加原 ID，以避免和 Vue 根布局重名。其他前端组件需核对是否仍在当前前端中。原菜单表的 `permission`、`status` 仅保留为历史参考，升级后以权限表为准。

## 升级现有库

1. 核对角色、成员、权限码、接口和菜单。系统管理员角色的**所有成员**都会获得系统管理能力。不得直接假定角色 ID 为 1。确认不存在同名自定义内置资源、等价路径变量、路由冲突或缺失父菜单。自定义接口需先归属到菜单，路径仅支持固定段、单段变量、单段星号和末尾双星号。
2. 在同一会话中显式设置 `@admin_role_id` 为确认的角色 ID，`@operator_id` 为其启用成员的用户 ID。将这两个 SET 语句置于 `001-menu-permissions.sql` 正文之前输入客户端。不要直接运行全新安装脚本。预检失败后先处理原因，再清理本次创建的检查过程 `polaris_check_menu_upgrade`。
3. 旧用户管理拆为查、增、改、状态、删和角色查询。旧角色管理拆为五项角色权限。只有原权限分配及指定系统管理员获得专用授权能力。旧角色菜单关系进入历史，实际导航由有效权限推导。
4. 检查系统管理员和有效成员、内置接口归属、授权差异、登录和菜单，再发布配套前后端。登录会话每次请求重新加载用户和有效授权。无需清空整个 Redis。
5. 这是一次性迁移，DDL 会隐式提交。中途失败时停止发布，回滚未提交事务并用备份还原库和旧应用，禁止在部分升级状态下重跑。

## 002 外链菜单

完成 001 的旧库使用同一组已核对的 `@admin_role_id`、`@operator_id` 执行 `002-external-links.sql`。先核对旧库无下级的 HTTP(S) 地址、标题、原角色菜单授权与目标角色，尤其确认归档关系来自 001 的整批迁移。对来源不明的旧授权需先人工核对。该脚本不修改表结构。

脚本将无权限的外链叶节点转为菜单，保留原 ID、地址、排序和隐藏标志。每个节点单独生成 `menu:link:<菜单ID>`，授予原关联角色和受保护的系统管理员。权限码冲突会回滚，检查错误后先清理本次创建的过程再重试。已绑定的外链不重复导入，之后的授权与撤权统一使用权限分配页。

## 003 会话版本与清理任务

已完成 001 和 002 的库，先核对 `roles.admin_key` 和唯一索引 `uk_system_admin` 已存在，`users.session_version` 与 `cleanup_tasks` 尚不存在。停用所有旧实例并备份，在目标库执行一次 `003-session-cleanup.sql`。核对已有用户的版本为 0、任务表为空，再启动新版本。全新安装已包含这些结构，跳过 003。

**所有旧令牌失效，用户须重新登录。** 新旧实例不能混跑。新版本不会读取旧的 `polaris:users:token` 索引。确认旧实例全部退出后，按变更流程单独处理旧索引和旧会话，避免清空整个 Redis。迁移含隐式提交的 DDL，失败时核对已执行的步骤，必要时从备份恢复。回退应用时须同时处理旧会话，防止恢复已吊销的凭证。

写事务、管理锁的默认超时分别由 `polaris.transaction.write-timeout-seconds`（10 秒）和 `polaris.transaction.admin-lock-seconds`（3 秒）控制。登录先写入有效期 60 秒的独立候选会话，数据库条件更新成功后激活，事务提交后才返回令牌。Redis 激活失败会回滚版本。提交结果未知时需重新核实登录状态，不自动重放。

### 排查和重试

以下运维 SQL 使用 004 升级后的表名。停留在 003 时表名仍为 `cleanup_tasks`。

任务和业务数据一起提交。提交后立即异步尝试，另按 `polaris.cleanup.poll-ms`（默认 5000 毫秒）每次扫描最多 50 条。认领有效期 60 秒，进程中断后可重新认领。清理失败从 5 秒开始指数退避，上限 1 小时。达到 `polaris.cleanup.max-failures`（默认 8 次）后转为 `FAILED`，保留错误类型和任务 ID。

检查日志中的 `cleanup_failure`、`cleanup_storage_failure`、`cleanup_deferred` 和 `cleanup_backlog`。超过计划执行时间或认领到期时间 5 分钟仍未处理会触发积压告警。按任务 ID 查到的 `SESSION` 版本是待清理的旧版本。已完成的记录保留为 `DONE`，按实际数据量另行规划归档。

```sql
SELECT id, kind, target_id, session_version, state, failures, next_attempt_at, last_error
FROM infra_cleanup_task
WHERE state IN ('FAILED', 'PENDING', 'RUNNING')
ORDER BY next_attempt_at LIMIT 50;
```

修复故障、确认实例并取得授权后，只重置指定的失败任务。将下方占位值替换为查询到的 UUID，核对影响行数为 1，再观察任务转为 `DONE`。影响行数为 0 时先重新查询。

```sql
SET @task_id = '<任务 UUID>';
UPDATE infra_cleanup_task
SET state = 'PENDING', failures = 0, claim_id = NULL, next_attempt_at = CURRENT_TIMESTAMP(6)
WHERE id = @task_id AND state = 'FAILED';
```

## 004 表名与审计

从 003 升级时暂停写入，备份全部表并确认可恢复。核对管理员 ID、系统管理目录、原登录历史及操作日志表存在，目标表名未占用。001 使用冻结的 `001-system-resources.sql`，不单独执行资源脚本。全新安装跳过 000 至 004。

在同一个 mysql 客户端会话中，将占位值换成已核对的有效系统管理员用户 ID，执行一次升级。脚本包含隐式提交的 DDL，失败后须从备份恢复并配套回退应用，不要在半升级状态重跑。

```sql
SET @operator_id = <管理员用户ID>;
SOURCE dev/migrations/004-audit.sql
```

- 系统基础表重命名为 `sys_tenant`、`sys_user`、`sys_role`、`sys_menu`、`sys_permission`、`sys_tenant_menu_config`。关系表使用 `sys_user_role_relation`、`sys_role_menu_relation`、`sys_role_permission_relation` 和 `sys_permission_dependency`。原清理任务表改为 `infra_cleanup_task`。
- `user_login_history` 和 `operation_log` 复制到 `audit_user_login_history` 与 `audit_user_operation`，保留原 ID、时间、设备与事件信息，分别生成独立的历史追踪标识。历史续期保留为 `LEGACY_RENEWAL`。当前未启用租户功能，审计表不含旧租户列。原始租户信息仅在备份中留存。历史请求、响应可能未脱敏，仅离线留存，接口不返回原文。复制和授权提交后删除两张旧表。
- 对照备份核对各表记录数、历史主键和关联、旧清理任务状态。两个菜单共新增列表与详情 4 个权限，详情依赖对应列表，仅授予系统管理员。普通角色按需分配，获授权者可查相应范围的全系统记录。详情查询本身会记入操作日志。
- `AUDIT_TRUSTED_PROXIES` 可配置逗号分隔的可信代理 CIDR。默认只用直连 IP，切勿在容器或代理层提前无条件信任转发头。`AUDIT_IPV4_XDB` 与 `AUDIT_IPV6_XDB` 指向独立维护的 ip2region 文件，更新文件后重启应用。未配置、地址不可识别或内网地址只保留 IP。按官方格式读取国家、省、市、运营商和国家代码。标准库不含区县，默认留空，扩展库可将区县追加为第六列。
- 通过响应头 `X-Request-Id`、应用日志 `requestId` 和两张日志表的 `request_id` 追踪同一次请求。`event_id` 与 `infra_audit_task.id` 相同。业务完成到异步入库之间存在丢失窗口。进程异常退出、队列满或任务入库失败不会回滚业务，需监控 `audit_capture_failed`、`audit_enqueue_failed` 等结构化错误，未入库事件无法通过任务表重放。
- 审计任务单独扫描，每 5 秒最多 50 条，认领有效期 60 秒。失败从 5 秒指数退避，最长 1 小时。`polaris.audit.max-attempts` 默认 8 次。监控 `audit_task_failure`、`audit_storage_unavailable`、`audit_scan_failed`、`audit_backlog` 和 `audit_region_unavailable`。失败任务留存脱敏载荷。成功清空载荷，7 天后清理完成任务。正式日志只追加、永久保存，不自动归档。

### 审计任务补偿

先查任务状态，修复故障并核对目标环境。取得授权后只重置指定失败任务，核对影响行数为 1 并观察最终状态。禁止直接修改正式审计日志。

```sql
SELECT id, state, failures, next_attempt_at, last_error, created_at, updated_at
FROM infra_audit_task WHERE state <> 'DONE' ORDER BY next_attempt_at LIMIT 50;

SET @task_id = '<任务 UUID>';
UPDATE infra_audit_task
SET state = 'PENDING', failures = 0, claim_id = NULL, next_attempt_at = CURRENT_TIMESTAMP(6)
WHERE id = @task_id AND state = 'FAILED' AND payload IS NOT NULL;
```

### 隔离集成测试

`TransactionProductionIT` 会写入合成数据、制造死锁、停止测试应用的 Redis 连接并模拟任务失败。只能连接本机单独创建的空白 MySQL 8 和 Redis 实例。使用非默认映射端口、临时 MySQL root 口令和无密码的隔离 Redis，端口只绑定回环地址。不要指向共享环境。

从仓库根目录通过 mysql 客户端在临时实例依次加载 `dev/schema.sql` 和 `console/src/test/resources/verification/fixtures.sql`。在当前进程设置环境变量 `POLARIS_TEST_MYSQL_PORT`、`POLARIS_TEST_REDIS_PORT`、`POLARIS_TEST_PASSWORD`，可选设置 `POLARIS_TEST_XDB` 指向测试用 IPv4 离线库，然后执行下列命令。测试后仅清理本次创建的实例及其数据卷。

```powershell
.\mvnw.cmd -pl console -am test "-Dtest=TransactionProductionIT" "-Dsurefire.failIfNoSpecifiedTests=false"
```

## 全新安装

先加载 `dev/schema.sql`，使用项目兼容的密码编码和受控流程准备管理员账号，再设置 `@operator_id` 并加载 `dev/data.sql`。脚本不包含默认账号密码。首次安装预检失败时，在重新执行前清理本次创建的检查过程 `polaris_check_first_admin`。确认管理员已启用并绑定角色再开放服务。不要单独运行共享的 `dev/system-resources.sql` 和 `dev/audit-resources.sql`。
