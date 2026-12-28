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

### domain 分包

- 领域层按「业务领域 → 职责 → 聚合」组织。以 `com.xsdq.polaris.domain` 为根，现有业务包为 `identity`（身份与访问管理，含预留的租户模型）、`product`（商品）、`procurement`（采购）、`inventory`（库存）。新增业务先确认所属限界上下文，禁止在领域层根包下按职责汇集不同业务的类。
- 领域内按需建立 `model`、`repository`、`policy`、`service`、`factory`、`event`，分别放置领域模型、仓储接口、领域策略、领域服务、领域工厂和领域事件。只创建实际使用的包。
- `model` 内按聚合分包。聚合根及其内部实体、值对象、标识和枚举放在一起，例如 `identity.model.role` 和 `identity.model.permission`。同一业务领域内多个聚合共用的模型可放在该领域的 `model` 包下。仓储接口放在所属领域的 `repository` 包，例如 `inventory.repository.StockRepository`。
- 领域测试与被测代码的包结构对应。移动类型时同步检查调用方、静态导入、Mapper XML 中的全限定类名及序列化兼容性，清理旧编译产物后验证。保持原有访问边界，避免为适配分包扩大可见性。

### application 分包

- 应用层按「业务领域 → 应用职责 → 业务对象或用例」组织。以 `com.xsdq.polaris.application` 为根，业务包与领域层使用一致的名称，如 `identity`、`product`、`inventory`、`procurement`。某项职责下的类型较多时再按业务对象细分，例如 `identity.command.user` 和 `identity.dto.role`。
- 按需设置职责包。`command` 放写操作输入，`query` 放查询条件，`dto` 放传输对象，`service` 编排用例和事务，`port` 声明用例所需的外部能力接口，`assembler` 负责应用数据与领域对象的转换，`policy` 放应用层特有策略。聚合的仓储接口和业务规则归属 `domain`。
- 审计采集和查询归入 `application.audit`，跨业务共用的操作人上下文、事务注解分别保留在 `application.security`、`application.transaction`。业务专属的认证、会话和授权能力归入 `application.identity`。
- 应用层测试与被测代码的包结构对应。仅调整分包时保留嵌套类型和包级访问边界，相互依赖的包级类型及调用方一同迁移。同步核对控制器、Spring 装配、静态导入和 Mapper XML 中的类型引用，覆盖嵌套类型映射及接口兼容性。

### 应用服务与 Controller 的职责

- 在业务领域的 `service` 下按业务能力分包，例如 `inventory.service.count`、`procurement.service.receipt` 和 `product.service.profile`。专用协作组件与用例就近存放，共用组件按业务语义分包，例如库存的 `movement`。不创建空包，不用 `helper`、`utils`、`manager` 汇集无关职责。保留领域内现有的 `command`、`query`、`dto`、`port`、`contract` 和 `assembler` 边界。
- 应用服务按用例拆分。同一流程的读写可放在一起，分别声明读写事务。采购下单和入库分别编排，共用供应商、渠道、SKU 有序加锁和明细准备逻辑。商品档案统一保存 SPU、SKU、规格、单位、条码和价格，规格纠错走独立用例和权限。保留按实际变更鉴权的顺序。
- Spring 在 `infrastructure` 显式装配应用服务和内部协作组件，按需构造器注入。写入或加锁的协作方法通过代理执行 `@ParticipatingWriteTransaction`，不得手动构造组件或自行重试。内部组件只在本领域使用，其他领域走 Contract。预占拆分、数量守恒、冲销限制、成本精度及策略切换规则交给领域模型或策略，跨领域事实通过 Port 或 Contract 获取。
- Controller 按业务资源和用例划分，关联紧密的入口可共享 Controller。只通过应用服务执行业务，不直接依赖仓储、Mapper、Port 或内部协作组件。HTTP 参数绑定、转换和文件上传校验留在 console。拆分后逐项核对原有请求、响应、权限、审计及脱敏声明。
- 构造器依赖超过 6 个、类超过 200 行或方法超过 60 行时，审视职责是否集中或存在重复。按业务内聚性决定是否拆分，不以数量作为测试失败条件。
- `ApplicationArchitectureTest` 检查业务能力包循环依赖、事务边界、命名和 Assembler 依赖，`ControllerArchitectureTest` 检查控制器访问边界。ArchUnit 只用于测试。商品、采购、库存 HTTP 契约由 `BusinessHttpContractTest` 对照 `console/src/test/resources/verification/business-http.txt` 验证，仅在确认接口变更后同步更新。

### 应用服务与数据转换

- 用例编排与事务入口统一命名为 `业务名称 + AppService`，例如 `ProductAppService`、`ReservationAppService`。协作对象按实际职责命名，例如 `ManagementAccess`、`CatalogWriter`。不强制拆分读写服务或为每个服务创建接口和实现类。
- 写入使用 `动词 + 业务对象 + Command`，每种业务意图只接收其需要的字段。语义和数据一致的入口可以共用命令。多个操作沿用同一 HTTP 请求格式时，在 `console` 将请求转换为各自的命令，参见 `StockOperationRequest`。查询条件使用 `Query` 后缀，无条件查询无需空对象。数据可见范围由服务端授权决定。
- 传输对象优先使用不可变的 `record`，名称体现用途并以 `DTO` 结尾。区分认证数据与管理端展示数据，避免将凭证带入响应。独立用例、跨服务复用的类型和外部能力接口独立成文件。仅属于一个对象的选项、规则等简单结构可保留嵌套，避免把多种职责集中在一个容器类中。
- `port` 中的接口按能力命名，例如 `CatalogReader`、`InventorySheetReader`。与实现重名时可加 `Port` 后缀，例如 `PurchaseStorePort`。端口不集中定义用例命令和展示 DTO。通过 `infrastructure` 显式装配实现，聚合仓储接口仍归属 `domain`。
- 复杂或重复的领域对象与应用数据转换放入对应的 `业务对象 + Assembler`。转换使用已加载的数据，遵循领域创建入口，不查询仓储、不鉴权、不管理事务、不写审计。权限判断留在策略和应用服务，业务校验留在领域模型。领域对象与 PO 之间的转换留在 `infrastructure`。
- 拆分类型时核对 HTTP 字段、默认值、嵌套结构、审计参数及事务语义，验证旧请求、响应序列化、Spring 装配和 Mapper XML。清理疑似未使用的类型或方法前，检查接口分派、方法引用、反射与配置、测试及外部调用风险，列明清理范围并取得用户确认。

### 读写分离与查询端口

- 保留轻量级 CQRS。业务写入及业务规则由领域模型维护。展示查询可直接读取应用层 DTO，禁止通过展示查询修改数据或替代领域决策。
- 聚合仓储接口放在 `domain.<领域>.repository`，实现及装饰器放在 `infrastructure.repository` 及其子包。数据库查询端口由 `application.<领域>.port` 定义，在 `infrastructure.query` 独立实现。禁止同一个类兼任领域仓储和展示查询适配器。
- Mapper 只负责持久化映射，不得直接或间接继承应用层 Port、领域仓储，禁止依赖应用服务。可继承 MyBatis-Plus 的 `BaseMapper` 及项目内部的 Mapper 基础接口。查询和仓储可复用 Mapper，组装已加载的规格、单位及条码等数据时复用 `infrastructure.persistence.assembler`，保留各自的事务、查询顺序和行锁。
- 查询 DTO 以 `DTO` 结尾，仅包含对应查询需要的字段。为兼容旧 HTTP 协议而保留的字段及空值由 `console` 响应模型组装，禁止在 SQL 中补无关的空列。仅在语义一致时通过 MyBatis 的 `<sql>` 和 `<include>` 复用过滤条件，列表与计数应共用过滤逻辑。
- `InfrastructureArchitectureTest` 随 Maven 测试检查 Mapper 依赖、领域仓储及查询实现的分包。新增数据库查询端口时同步登记在测试的 `QUERY_PORTS` 中。文件解析器等非数据库能力按实际职责分类。ArchUnit 版本由根 POM 统一维护，仅使用测试作用域。

### 跨领域协作

- 正向调用使用能力提供方的 `application.<领域>.contract.<能力>`。接口只暴露协作所需的请求、结果和事实快照。调用方按需注入接口，禁止直接访问其他领域的应用服务、内部 DTO、仓储、聚合或实体。库存入库、到货分配、退货、成本调整和冲销各有独立接口，同一应用服务可实现多个相关接口。
- 反向查询由使用方在自身 `port` 声明所需事实，由 `infrastructure` 通过 Mapper XML 实现，防止应用层循环依赖。例如商品通过 `SkuUsageReader` 查询规格使用情况，库存通过 `PurchaseSupplyReader` 锁定待到货采购行。只返回用例需要的数据，保留原有锁和事务语义。
- 跨领域标识由所属领域提供独立的强类型 ID，如 `SkuId`、`OrderLineId`、`BatchId`。只公开确实需要共享的标识。通用参数校验复用 `common.validation.Preconditions`。库存数量和材料入库规则分别由 `StockPolicy`、`MaterialReceiptPolicy` 维护。
- 端口和实现按职责拆分，通过 Spring 按接口类型构造器注入。查询、预占、到货分配、盘点、不良品、库存操作、通知和采购供给查询分别维护。允许多个实现复用同一 Mapper，避免重新引入统一承接所有职责的接口。
- `ApplicationArchitectureTest` 随 Maven 测试检查分层、跨领域访问、应用层循环依赖、接口职责和库存协作的事务声明。新增公开标识时同步核对共享清单。ArchUnit 仅用于测试。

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

### 持久化与 SQL 管理

- MySQL 表名使用小写下划线和单数名词。系统管理用 `sys_`，审计事实用 `audit_`，统计汇总用 `stat_`，可重试任务等基础设施用 `infra_`。关系表使用 `_relation`，有明确业务含义时用 `sys_permission_dependency` 这类具体名称。
- 业务表统一以 `biz_` 开头，再按领域区分。商品用 `biz_prd_`，采购用 `biz_pur_`，库存用 `biz_inv_`，零售用 `biz_sal_`，顾客用 `biz_crm_`，售后用 `biz_afs_`，收付款用 `biz_fin_`。业务关系表和业务流水同样遵循该规则。
- 新安装更新 `dev/schema.sql`、`dev/data.sql` 及相应资源脚本。旧库提供独立增量迁移，保留主键及历史关联。同步核对 PO、Mapper XML、内置授权、测试和运维文档。历史迁移按当时的物理表名执行。

- 展示查询允许跨领域 JOIN。涉及业务判断或加锁时，通过明确的协作接口或反向查询端口获取事实。跨领域写入必须调用表所属领域的 `contract`，禁止在本领域 Mapper 直接修改其他领域的表。
- 运行时数据访问统一使用 MyBatis-Plus 和 Mapper XML。单表基础操作优先用 `BaseMapper`，简单条件用 Lambda Wrapper。自定义 SQL（包括联表查询、批量写入、审计归档和行锁）放在 `infrastructure/src/main/resources/mapper/` 下与 Mapper 接口同名的 XML 中。
- 禁止在 Java 中用 JdbcTemplate、原生 JDBC、SQL 注解或 Wrapper 的原始 SQL 片段编写业务 SQL。Mapper 接口声明方法和参数，XML 用 `#{...}` 绑定值，多参数方法显式标注 `@Param`。表名和列名在 XML 中明确指定，不拼接外部输入。
- 仓储负责聚合与持久化模型转换、关联差异计算和调用 Mapper。自定义 SQL 显式保留适用的逻辑删除、审计及租户过滤规则。变更批量操作、事务或锁时，验证空集合、历史记录保留、回滚及并发行为等相关场景。
- Redis 缓存的键、序列化、读写和失效实现统一放在 `infrastructure.cache`。仓储装饰器放在 `infrastructure.repository.decorator`，按「增强能力 + 仓储接口名」命名，例如 `CachingRoleRepository`。
- 装饰器实现领域仓储接口，构造器通过同一接口接收被装饰仓储，禁止直接依赖具体仓储实现类。用 Spring `@Qualifier` 显式指定委托 Bean，仅将默认对外的最外层仓储标为 `@Primary`。调整装配时测试默认注入和委托路径，防止歧义或循环依赖。
- 关联关系差异统一由 `RelationSynchronizer` 计算。移除时带操作人归档，重新关联时插入新记录，禁止复用历史行或全量删后重建。

### 事务与验证

- 应用服务划定事务边界，默认一个事务只修改一个聚合。业务要求多个聚合同时成功或失败时，说明必须原子提交的原因，由应用服务在同一本地事务中协调各聚合。
- 跨领域写入由最外层应用服务开启事务。内部协作写方法使用 `@ParticipatingWriteTransaction`，通过 Spring 代理加入已有的 `READ_COMMITTED` 写事务，缺少事务、只读或隔离级别不兼容时拒绝执行。异常向外传播并整体回滚，超时和死锁重试由最外层用例控制。采购入库按 SKU 去重、升序加锁，订单进度、库存流水及到货预占必须原子提交。
- 查询入口用 `@ReadTransaction`，写入口用 `@WriteTransaction`。写事务采用 `REQUIRED` 和 `READ_COMMITTED`，默认超时 10 秒。受检异常、运行时异常及 Error 均回滚。禁止吞掉异常、通过类内自调用绕开代理或加入只读及隔离级别不兼容的事务。禁用 `NESTED`。
- 用户、角色、权限、菜单的管理写入先通过 `ManagementAccess.write` 锁定 `sys_role.admin_key = 1`，再读取授权和业务状态。管理员锁查询默认超时 3 秒。与共享状态无关的耗时准备放在加锁前。行锁和清理任务入库使用 `MANDATORY`，必须已有写事务。
- 只对可重新加载状态且没有不可回滚副作用的最外层用例显式设置 `replayable = true`。仅当确认本次物理事务已回滚且 MySQL 返回死锁 1213 / 40001 时，退避后重开事务，含首次最多 3 次。业务异常、超时、外层事务和提交结果未知时禁止自动重试。
- 登录、退出按单个用户的当前会话版本条件更新。冻结、删除在同一事务推进版本。普通资料更新不得覆盖版本。登录先准备短期独立候选会话，版本更新成功后才激活，提交后返回令牌。鉴权核对用户状态、MySQL 版本与 Redis 会话 ID。续期只操作当前 Redis 会话。
- 会话及角色、权限缓存清理通过 `CleanupOutbox` 与业务数据同事务写入。提交后立即调度，失败退避重试。仅任务处理可用 `REQUIRES_NEW` 短事务认领和登记结果，Redis 操作在事务外执行。清理必须幂等，按旧版本清理会话，禁止误删新会话。失败告警和人工重试见 `dev/migrations/README.md`。
- 其他外部操作默认在提交后执行，说明失败时的重试或补偿办法。必须立即生效时，明确回滚、提交失败和外部操作失败的处理方式，按需使用领域事件。
- 按改动覆盖成功与失败场景。领域测试验证业务规则和非法状态变化。涉及多聚合事务或提交后操作时，验证回滚后的数据状态、外部操作的执行时机及失败处理。并发、锁和故障恢复用隔离的 MySQL 与 Redis 实例验证，禁止用日常开发库做故障注入。

### 审计约束

- 登录和操作日志共用 `AuditQuery`，分别维护列表与详情 DTO、查询端口、Mapper 和 XML。使用有明确含义的应用服务方法，禁止通过布尔参数切换日志类型或数据表。验证原 HTTP 字段、空值、分页、历史数据脱敏和四项 RBAC 权限。
- HTTP 采集层使用 `AuditEvent.login`、`AuditEvent.operation` 创建事件，依赖应用层 `AuditPublisher`，禁止直接调用基础设施的消费者。`AuditPublisherImpl` 负责异步提交和独立事务入队，`AuditWorker` 负责认领、消费、失败重试与清理。修改事件时必须验证历史 JSON 载荷可重放、幂等、失败恢复和业务事务隔离。

- 在 Controller 方法上显式声明 `@AuditOperation`。覆盖业务写入、敏感查询、导入与导出。普通查询默认不采集。无需记录操作日志的写入口用 `@AuditIgnore` 写明原因。新增接口须通过 `AuditPolicyTest`。
- 操作名取鉴权命中的 API 菜单标题，保存当时的权限码。HTTP 层统一处理鉴权、参数绑定等提前失败。一次请求只产生一个最终操作结果，内部重试和事务回滚不得产生虚假变更。登录及登出走独立会话审计。
- application 仅通过 `AuditFacts` 提交已加载的、明确允许记录的字段快照，禁止为审计重新读取聚合。仅在事务提交后记录真实变更。应用服务不声明审计注解，不负责持久化日志。
- 进入异步队列前按 `ignore`、`mask`、`keep` 规则脱敏并限制大小。密码、令牌、密钥和会话凭证始终排除。响应只保存摘要，不记录文件内容。请求追踪 ID 关联应用日志和两类审计记录，事件 ID 用于任务幂等。
- `audit_user_login_history` 和 `audit_user_operation` 只追加、永久保留。独立的 `infra_audit_task` 在业务结果确定后异步入库，失败不影响业务或 `infra_cleanup_task`。完成后清空载荷，7 天后仅清理成功任务。失败记录保留到人工处理。
- 当前系统没有租户隔离，日志列表、详情分别按 RBAC 鉴权，默认仅授予系统管理员。新接入租户隔离前需重新核对审计可见范围。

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

## 做/不做

### 做

- 尽量减少改动，只进行局部修改；遵循附近文件中已有的模式。
- 复用现有代码，使功能组件化、代码符合SOLID规范、类名变量名命名清晰、依赖明确、可插拔复用。
- 保持后端/前端边界清晰。
- 在可行的情况下，在更改的逻辑附近添加或更新测试。

### 不做

- 不要进行与任务无关的大范围重构。
- 如果maven/npm现有的依赖项已经能够解决问题，就不要引入新的依赖项。
- 除非明确要求，否则不要更改公共 API/CLI 行为。
- 除非任务与 CI 相关，否则不要编辑 CI 工作流语义。

## 安全更改工作流程

1. 首先了解范围：阅读相关模块以及一个现有的类似实现。
2. 做出最小可行的改变。
3. 先进行最小验证，再进行完整验证。
4. 总结一下发生了哪些变化，执行了哪些操作，以及剩余风险。

## 当不确定时

- 首先要问清楚：目标范围、兼容性限制以及是否允许行为/API 更改。
- 在编写代码之前，先拟定一个简短的计划：
- 步骤 1：确认要执行 touch 操作的文件。
- 步骤 2：实施最小化补丁。
- 步骤 3：执行约定的验证命令。
- 步骤 4：报告差异 + 验证结果 + 后续选项。
