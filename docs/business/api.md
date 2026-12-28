# 首期接口与授权清单

[可编辑图稿](https://ardot.tencent.com/file/762219674786652) · [业务边界与设计](README.md)

菜单与接口由迁移脚本登记。系统管理员可通过现有权限分配页授权，查询是同组操作的基础。界面隐藏入口和服务端拒绝请求分别验证。审核角色可读取台账，只有成本权限才可查看库存金额。采购台账包含采购成本，应只授给允许知悉进价的用户。

## 商品中心

| 方法 | 路径 | 权限 | 用途 |
| --- | --- | --- | --- |
| GET | `/api/products` | `biz:product:query` | 商品档案 |
| POST | `/api/products/sku` | `biz:product:edit` | 维护商品规格 |
| POST | `/api/products/spu` | `biz:product:group` | 维护商品资料 |
| POST | `/api/products/price` | `biz:product:price` | 调整零售价 |
| POST | `/api/products/corrections` | `biz:product:correct` | 复核影响、登记原因并纠正已有业务的规格 |
| GET | `/api/products/categories` | `biz:product:categories` | 分类视图及模板 |
| GET | `/api/products/brands` | `biz:product:brands` | 品牌及关联商品 |
| POST | `/api/products/attributes` | `biz:product:attribute` | 维护全局属性 |
| POST | `/api/products/templates` | `biz:product:template` | 保存分类模板 |
| POST | `/api/products/categories` | `biz:product:category` | 维护商品分类 |
| POST | `/api/products/brands` | `biz:product:brand` | 维护品牌 |
| GET | `/api/products/labels/{id}` | `biz:product:label` | 内部标签。type 可选 sku、batch、material，qr 为 true 生成二维码 |

自 008 起，`spu`、`sku`、`price` 均接收完整的 `ProductData.Sheet`，返回 SPU ID。原来先创建空 SPU 再单独添加 SKU 的调用方式已停用。请求示例见 [隔离验证脚本](../../dev/verify-business.ps1)。服务端按实际差异检查权限，新建商品同时需要维护商品、维护规格及定价权限。变更规格用途须提交确认标记和商品版本，任一规格失败将回滚整个档案。

每条 SKU 对应 `profile.details` 中同位置、同 ID 的一条记录。公共属性和规格属性以稳定的属性编码为键，值为字符串数组，枚举保存选项 ID。数值按固定单位录入，数值范围按下界、上界排序。已有业务的规格纠错通过专用入口复核当前影响，单据保留创建时的商品及规格快照。

## 采购管理

| 方法 | 路径 | 权限 | 用途 |
| --- | --- | --- | --- |
| GET | `/api/procurement` | `biz:purchase:query` | 查询采购台账 |
| POST | `/api/procurement/suppliers` | `biz:purchase:supplier` | 维护供应商 |
| POST | `/api/procurement/channels` | `biz:purchase:channel` | 维护采购渠道 |
| POST | `/api/procurement/orders` | `biz:purchase:order` | 创建采购订单 |
| POST | `/api/procurement/orders/{id}/close` | `biz:purchase:close` | 关闭采购余量 |
| POST | `/api/procurement/receipts` | `biz:purchase:receive` | 确认采购入库 |
| POST | `/api/procurement/receipts/{id}/reverse` | `biz:purchase:reverse` | 无后续业务的入库整单冲销 |
| POST | `/api/procurement/returns` | `biz:purchase:return` | 采购退货 |
| POST | `/api/procurement/settlements` | `biz:purchase:settle` | 退货结算 |
| POST | `/api/procurement/adjustments` | `biz:purchase:adjust` | 成本调整 |

## 库存管理

| 方法 | 路径 | 权限 | 用途 |
| --- | --- | --- | --- |
| POST | `/api/inventory/counts/preview` | `biz:inventory:preview` | 预览盘点表 |
| POST | `/api/inventory/counts/confirm` | `biz:inventory:confirm` | 批量确认盘点 |
| GET | `/api/inventory` | `biz:inventory:query` | 查询库存 |
| GET | `/api/inventory/costs` | `biz:inventory:cost` | 查询库存成本 |
| POST | `/api/inventory/preview` | `biz:inventory:preview` | 导入预览 |
| POST | `/api/inventory/opening` | `biz:inventory:open` | 期初入库 |
| POST | `/api/inventory/issues` | `biz:inventory:issue` | 领料出库 |
| POST | `/api/inventory/reservations` | `biz:inventory:reserve` | 预占库存 |
| POST | `/api/inventory/releases` | `biz:inventory:release` | 释放库存 |
| POST | `/api/inventory/allocations` | `biz:inventory:allocate` | 关联采购需求 |
| POST | `/api/inventory/counts` | `biz:inventory:count` | 启动盘点 |
| POST | `/api/inventory/counts/{id}/confirm` | `biz:inventory:confirm` | 确认盘点 |
| POST | `/api/inventory/defects` | `biz:inventory:defect` | 登记不良品 |
| POST | `/api/inventory/defects/{id}/resolve` | `biz:inventory:resolve` | 处置不良品 |
| POST | `/api/inventory/corrections` | `biz:inventory:correct` | 调整数量 |
| POST | `/api/inventory/reversals` | `biz:inventory:reverse` | 单据冲销 |

## 分阶段使用

1. 商品中心先建立分类与品牌，再建立 SPU 并添加规格。商品编码由系统生成，基础单位放首行，其余单位的价格为空表示按基础价换算。扫描包装码定位到具体 SKU 和单位。
2. 采购管理选择已有供应商和渠道。按单收货必须传订单行，直接收货不绑定订单。实收和订单单位数量分别登记，费用允许为负表示折扣。库存入账必须和收货确认同时生效。
3. 库存管理按业务引用追溯占用和领用。领用不传预占编号时只能用可用量。单据编号稳定，重复提交相同业务标识时不得重复写入。对盘点差异、报损、冲销和价格调整分别校验原因。
