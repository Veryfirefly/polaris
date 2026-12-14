# Polaris AI 协作规范

本规范适用于整个 Polaris 仓库。默认使用中文沟通。

## 项目背景

- polaris是一个基于DDD开发设计的后端管理系统，具有java后端和独立的前端/Vue2+AntDesign应用程序。
- 前端代码位于console-ui。
- 后端代码为各maven module，在浏览根目录下的pom/modules查看。

## 项目设置

- 需要Java 25。
- 需要maven 3.6.3及以上。
- 需要vue2。

## 沟通与执行

1. 修改前查看工作区状态和相关差异，保留用户已有的修改。阅读相关代码、测试、配置和文档，优先参考同一模块中的相似实现。
2. 查阅后仍有疑问时，每次只问用户一个问题。收到回答后，再继续相关工作或提出下一个问题。
3. 需求明确且未触发下方确认条件时，直接执行。沿用现有分层和代码风格，复用已有脚本，只做完成任务所需的最小改动。发现无关问题时只报告。
4. 先验证改动直接影响的行为，再按影响范围扩大检查。交付前核对最终差异，确保自己的修改都与任务相关。

Git 默认只读，可查看状态、差异和历史。暂存、提交、切换分支、推送等写操作仅在用户明确要求时执行，范围限于用户指定的操作和内容。

## 需要先确认的改动

遇到以下任一情况，先说明方案、涉及的模块或文件、影响范围、风险和验证方式，等用户明确确认后再修改。执行中发现改动超出已确认范围时，暂停相关工作，说明新增影响并重新确认。

- 修改数据库表结构或迁移数据。
- 改变租户隔离或权限规则。
- 新增依赖。
- 修改对外 API、前后端请求或响应格式、跨模块共享的 Java 接口或方法签名。
- 调整模块边界，或在同一任务中修改两个及以上模块。下表每行各算一个模块。
- 大范围重构或删除。

## 项目与模块

Polaris 管理系统。涉及用户、角色或数据访问时，对照 `dev/功能需求.md` 核对租户隔离和权限要求，并检查实际实现。

| 模块 | 职责与入口 |
| --- | --- |
| `console` | Spring Boot 启动类 `com.xsdq.polaris.PolarisApplication`、REST 控制器、请求与响应转换、全局异常处理 |
| `application` | 应用服务编排用例，接收命令或查询，返回 DTO |
| `domain` | 领域模型、业务策略、领域服务和仓储接口 |
| `infrastructure` | 仓储实现、MyBatis-Plus 映射、Redis 缓存、Spring Security 和服务装配 |
| `common` | 公共异常、业务码、统一响应与分页结构 |
| `console-ui` | Vue 2 与 Ant Design Vue。入口为 `src/main.js`，页面在 `src/views/`，接口调用在 `src/api/` |

`archive/legacy-single-module/` 是历史代码，定位当前后端实现时以根 `pom.xml` 列出的模块为准。只在任务涉及 CI 时改动 `.github/workflows/` 的执行逻辑。

## DDD 开发约束

以下规则适用于新增和本次直接修改的业务逻辑。与旧实现冲突时，改动范围内遵循本节，范围外的问题只报告。仍按「需要先确认的改动」处理跨模块、接口和权限等变更。

### 业务边界与依赖

- 先明确用例属于哪个限界上下文。对写操作，明确由哪个聚合根保证哪些业务规则始终成立。沿用现有 Maven 分层，在各层内按业务语义分包。各上下文独立维护模型，通过明确的接口或事件协作。
- `domain` 只依赖 JDK 和 `common` 中的通用类型。`application` 可以使用 `@Transactional`，通过接口调用外部能力。Spring Bean 装配、仓储实现、Mapper、持久化对象（PO）和缓存操作放在 `infrastructure`。

### 聚合与值对象

- 所有业务写操作都通过聚合根表达。即使只改昵称，也调用 `User.changeNickname`。用体现业务意图的方法控制状态变化，禁止通过通用 setter、可写集合或直接更新表字段绕过聚合根。
- 聚合根维护内部实体和集合，对外只提供只读视图或不可变快照。跨聚合只持有强类型 ID，例如 `User` 保存 `RoleId`，`Role` 保存 `PermissionId`。
- 有独立业务规则、格式约束或容易混用的概念，建模为不可变值对象，在构造时校验，例如 `Account` 和 `Email`。简单字段可保留基础类型。
- 新建聚合用 `create` 校验创建规则，创建过程复杂时再引入领域工厂。`reconstitute` 仅供持久化映射还原已有聚合，保留原标识、状态和时间，不重放创建行为。

### 规则、仓储与接口

- 单个聚合内的规则由聚合根或值对象保证。跨聚合的业务判断交给领域服务或策略。领域服务可通过 `domain` 中的仓储接口读取聚合。
- 应用服务编排用例，负责加载聚合、调用领域行为和组织返回结果。保存和删除统一由应用服务通过领域仓储接口发起。仓储实现负责领域对象与 PO 的转换。
- 简单查询可复用仓储。复杂列表和报表可在 `application` 定义只读查询接口，由 `infrastructure` 直接查询并返回 DTO。保留适用的权限和租户过滤，禁止通过只读接口写入。
- `console` 处理 HTTP 协议与格式转换。字段和语义一致时可复用应用层的 Command、Query 或 DTO，否则单独定义请求或响应类型。禁止将领域对象或 PO 直接作为 HTTP 请求或响应。

### 事务与验证

- 应用服务划定事务边界，默认一个事务只修改一个聚合。业务要求多个聚合同时成功或失败时，说明必须原子提交的原因，由应用服务在同一本地事务中协调各聚合。
- 缓存失效、会话吊销等操作默认在事务提交成功后执行，明确失败时的重试或补偿办法。业务要求立即生效时，单独说明如何处理提交失败、回滚和外部操作失败。按需使用领域事件。
- 按改动覆盖成功与失败场景。领域测试验证业务规则和非法状态变化。涉及多聚合事务或提交后操作时，验证回滚后的数据状态、外部操作的执行时机及失败处理。

## 开发环境与启动

- **后端**　在仓库根目录用 `.\mvnw.cmd -v` 核对 JDK 25。启动前检查 `console/src/main/resources/application.yaml` 中的 MySQL、Redis 连接和服务端口（默认 8080）。运行 `.\mvnw.cmd -pl console -am package` 后，用 `java -jar console/target/polaris-console.jar` 启动。
- **前端**　在 `console-ui/` 使用 Node.js 和 Yarn。首次安装依赖用 `yarn install`，Windows 下用 `yarn serve` 启动（默认 8000）。联调前核对 `.env.development` 中的 `VUE_APP_API_BASE_URL` 是否指向目标后端。
- **数据**　查表结构看 `dev/schema.sql`，查演示数据看 `dev/data.sql`。两个脚本都指定了 `polaris` 库，执行前核对目标实例。

## 排查问题

先复现并记录预期与实际结果。联调时从浏览器网络面板核对请求方法、路径、HTTP 状态和业务码，按请求时间对照后端日志。日志级别见 `application.yaml` 的 `logging.level`。分享排查信息时隐去密码、令牌和签名密钥。

- **接口数据异常**　以用户列表为例，从 `console-ui/src/api/system.js` 的 `listUsers` 沿 `GET /api/system/users` 查到 `SystemUserController`、`UserAppService` 和 `UserRepositoryImpl.findPage`。前端 `console-ui/src/utils/request.js` 在 `code === 0` 时已返回 `data`，列表页直接读取 `records` 和 `total`。
- **异常与权限**　业务异常查 `PolarisExceptionAdvice`。已携带令牌仍返回 401 时查 `JwtTokenAuthenticationFilter`，接口返回 403 时查 `DatabaseDecisionAuthorizationManager`。
- **菜单缺失**　核对 `GET /api/auth/menus` 是否返回目标菜单，再查 `console-ui/src/router/generator-routers.js` 中的 `parentId` 关联和组件映射。
- **缓存不一致**　直接执行 SQL 会绕过应用的缓存失效逻辑。先核对数据库与缓存差异。`dev/flush-polaris-cache.ps1` 会删除目标 Redis 中的 `polaris:*` 键，按大范围删除规则处理。

## 验证与交付

修复缺陷时补充能复现原问题的回归测试。新增行为时补充关键用例。后端测试放在对应模块的 `src/test/java/`，前端测试按 `console-ui/jest.config.js` 的匹配规则放置。

| 改动范围 | 验证方式 |
| --- | --- |
| 仅文档 | 检查差异、路径和命令是否与当前配置一致 |
| 单个后端模块 | 在根目录运行模块及其依赖的测试，例如 `.\mvnw.cmd -pl infrastructure -am test`。按实际修改替换模块名 |
| 前端 | 在 `console-ui/` 运行 `yarn lint:nofix` 和相关的 `yarn test:unit`。涉及构建或打包时加跑 `yarn build` |
| 跨模块或公共接口 | 在根目录运行 `.\mvnw.cmd test`，检查受影响的调用方。涉及前端时同时验证对应页面和接口 |
| 租户或权限逻辑 | 覆盖本租户有权限、无权限和跨租户访问场景，对照业务规则检查允许和拒绝的结果 |

根 `pom.xml` 默认跳过 Checkstyle，Spotless 排除了 `src/**`。报告格式检查结果时以实际覆盖的文件为准。

交付时简述改动、实际执行的检查、结果和剩余风险。若验证受阻、测试被跳过或未发现用例，说明原因和未验证的范围。
