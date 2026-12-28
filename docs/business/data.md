# 数据模型与数据字典

[业务边界](README.md) · [验收](delivery.md)

MySQL 8 单店。业务表以 biz_ 加领域和单数名词命名。sys_ 只保存人员、角色和访问控制，audit_ 保存审计事实，infra_ 处理投递，stat_ 保存可重建统计。首期只创建商品、采购、库存表。下图中虚线对应跨聚合的标识引用。

```mermaid erDiagram
  biz_prd_category ||..o{ biz_prd_spu : groups
  biz_prd_brand |o..o{ biz_prd_spu : brands
  biz_prd_spu ||..o{ biz_prd_sku : defines
  biz_prd_sku ||--|{ biz_prd_unit : offers
  biz_prd_unit ||--o{ biz_prd_barcode : recognizes
  biz_pur_supplier ||..o{ biz_pur_order : supplies
  biz_pur_channel ||..o{ biz_pur_order : sources
  biz_pur_order ||--|{ biz_pur_order_line : orders
  biz_pur_order |o..o{ biz_pur_receipt : receives
  biz_pur_receipt ||--|{ biz_pur_receipt_line : contains
  biz_pur_receipt_line |o..o{ biz_inv_batch : produces
  biz_prd_sku ||..o{ biz_inv_batch : stocked
  biz_inv_batch ||--o{ biz_inv_material : cuts
  biz_inv_batch ||..o{ biz_inv_flow : traces
  biz_prd_sku ||..o{ biz_inv_reservation : holds
  biz_inv_reservation ||..o{ biz_inv_allocation : links
  biz_pur_order_line ||..o{ biz_inv_allocation : covers
  biz_inv_batch ||..o{ biz_pur_return : returns
  biz_pur_return ||--o{ biz_pur_settlement : refunds
  biz_inv_batch ||..o{ biz_pur_adjustment : revalues
  biz_inv_batch ||..o{ biz_inv_defect : isolates
  biz_prd_sku ||..o{ biz_inv_count : counts
  biz_crm_customer ||..o{ biz_sal_sale : buys
  biz_sal_sale ||--|{ biz_sal_line : lists
  biz_sal_line ||..o{ biz_afs_certificate : identifies
  biz_sal_sale ||..o{ biz_fin_receivable : owes
  biz_fin_receivable ||..o{ biz_fin_allocation : collects
  biz_fin_payment ||--|{ biz_fin_allocation : applies
  biz_afs_certificate |o..o{ biz_afs_case : services
  biz_afs_case ||..o{ biz_afs_resolution : resolves
  biz_afs_supplier_case ||..o{ biz_afs_resolution : groups
```

## 首期逻辑字典

数量及换算系数保留六位小数，成本分配记录总金额和基础数量。结算金额以元计至分。时间精度到微秒，前端按门店时区录入和展示。库存与单据行的业务引用用于追溯，不通过修改原单纠错。物理列定义和精度以各阶段迁移脚本为准。

| 表名（省略 biz_） | 主要内容与约束 | 查询路径 |
| --- | --- | --- |
| prd_category、prd_brand | 名称、分类父级、启停。活动名称唯一，禁止自引用 | 名称、上级 |
| prd_spu | 类别、品牌、品名、实物或服务、默认策略 | 分类、品牌、名称 |
| prd_sku | 自动编码、规格组合、覆盖策略、允许小数、余料阈值、质保期限与凭证模式、版本 | 编码唯一、同款规格唯一 |
| prd_unit、prd_barcode | 基础与包装单位、换算率、单独售价或继承、可选多码 | SKU 与单位唯一、有效条码全局唯一 |
| pur_supplier、pur_channel | 名称、联系人、联系方式、渠道 | 分开维护，不以渠道复制供应商 |
| pur_order、pur_order_line | 订单号、供货方、渠道、状态、费用、应到与实到、关闭原因 | 单号、未到货行 |
| pur_receipt、pur_receipt_line | 来源订单可空、行价和实收、两级费用、质保、成本 | 来源订单、实收批次 |
| pur_return、pur_settlement | 原入库批次、退货成本、约定退款、费用、实际退款或抵扣、差异原因 | 未结清退货、原批次 |
| pur_adjustment | 关联批次、成本增减、在库和出库差额、原因、操作者 | 批次、调整时间 |
| inv_batch、inv_material | 来源单、来源类别、实物或核算来源、SKU、可用余量、预占、成本余额、材料编号 | SKU 和入库顺序、剩余连续长度 |
| inv_flow | 动作、请求标识、批次、来源业务、数量与成本增减、操作人、发生时间 | 业务引用、批次时间，禁止覆盖 |
| inv_reservation、inv_allocation | 来源单、已占、已领、缺口、预计使用时间、到期规则、待到货绑定 | 业务单、采购行、到期日 |
| inv_count、inv_defect、inv_defect_log | 盘点快照、实盘数、差异、独立故障件来源、状态和流转金额 | 实盘时间、SKU、供应商与状态 |
| inv_operation、inv_reversal | 业务请求、操作人、原因、原始流水与反向操作的关联 | 请求号、原始流水唯一 |
| inv_notice | 提醒接收人、原业务单号、内容和生成时间 | 接收人、生成时间 |

## 后续逻辑字典

| 上下文 | 记录 | 关键不变量 |
| --- | --- | --- |
| CRM | biz_crm_customer 保存姓名、联系方式、授权与默认账期 | 销售记录保留当次授权、约定日期与经办信息 |
| 零售 | biz_sal_sale、biz_sal_line、biz_sal_return、biz_sal_reservation | 交易价格、包装及批次按发生时快照，累计退货受原出库限制 |
| 收付款 | biz_fin_receivable、biz_fin_payment、biz_fin_allocation | 每笔分配之和等于实收，已收不重复计销售 |
| 售后 | biz_afs_certificate、biz_afs_case、biz_afs_supplier_case、biz_afs_resolution | 凭证按件唯一。顾客与供应商各自的起算和到期日分开 |
| 统计 | stat_stock_day、stat_margin_day | 统计日、来源事件、调整版本防重。分别保存收入、原成本和调整额 |

## 数据迁移

新安装从仓库根目录执行 dev/schema.sql 和 dev/data.sql。既有库按 dev/migrations/README.md 所列版本逐个升级。先验证已备份库可恢复，禁止对已经升级的库重放初始化。授权种子只向受保护的系统管理员角色授予新增权限。升级失败时停写，保留错误记录并按版本恢复，MySQL DDL 不依赖事务回滚。
