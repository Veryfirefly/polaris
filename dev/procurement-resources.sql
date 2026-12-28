-- 采购管理导航、API、依赖及首次授权
INSERT INTO sys_permission (name, code, builtin) VALUES
    ('查询采购台账', 'biz:purchase:query', 1),
    ('维护供应商', 'biz:purchase:supplier', 1),
    ('维护采购渠道', 'biz:purchase:channel', 1),
    ('创建采购订单', 'biz:purchase:order', 1),
    ('关闭采购余量', 'biz:purchase:close', 1),
    ('确认采购入库', 'biz:purchase:receive', 1),
    ('采购退货', 'biz:purchase:return', 1),
    ('退货结算', 'biz:purchase:settle', 1),
    ('成本调整', 'biz:purchase:adjust', 1),
    ('冲销采购入库', 'biz:purchase:reverse', 1);

INSERT INTO sys_menu(parent_id,name,path,redirect,type,sort,icon_path,title,builtin)
VALUES (0,'BusinessPurchase','/procurement','/procurement/orders',0,4,'shopping-cart','采购管理',1);
SET @directory_id = LAST_INSERT_ID();
INSERT INTO sys_menu(parent_id,name,path,component,type,sort,icon_path,title,builtin)
VALUES (@directory_id,'BusinessPurchasePage','/procurement/orders','business/orders/index',1,1,'shopping-cart','采购业务',1);
SET @page_id = LAST_INSERT_ID();

INSERT INTO sys_menu(parent_id,name,title,type,method,url,permission_id,sort,builtin)
SELECT @page_id, x.route_name,x.title,2,x.method,x.url,p.id,x.sort,1 FROM (
    SELECT 'ApiPurchase_query' route_name, '查询采购台账' title, 'GET' method, '/api/procurement' url, 'biz:purchase:query' code, 1 sort
    UNION ALL SELECT 'ApiPurchase_supplier' route_name, '维护供应商' title, 'POST' method, '/api/procurement/suppliers' url, 'biz:purchase:supplier' code, 2 sort
    UNION ALL SELECT 'ApiPurchase_channel' route_name, '维护采购渠道' title, 'POST' method, '/api/procurement/channels' url, 'biz:purchase:channel' code, 3 sort
    UNION ALL SELECT 'ApiPurchase_order' route_name, '创建采购订单' title, 'POST' method, '/api/procurement/orders' url, 'biz:purchase:order' code, 4 sort
    UNION ALL SELECT 'ApiPurchase_close' route_name, '关闭采购余量' title, 'POST' method, '/api/procurement/orders/{id}/close' url, 'biz:purchase:close' code, 5 sort
    UNION ALL SELECT 'ApiPurchase_receive' route_name, '确认采购入库' title, 'POST' method, '/api/procurement/receipts' url, 'biz:purchase:receive' code, 6 sort
    UNION ALL SELECT 'ApiPurchase_return' route_name, '采购退货' title, 'POST' method, '/api/procurement/returns' url, 'biz:purchase:return' code, 7 sort
    UNION ALL SELECT 'ApiPurchase_settle' route_name, '退货结算' title, 'POST' method, '/api/procurement/settlements' url, 'biz:purchase:settle' code, 8 sort
    UNION ALL SELECT 'ApiPurchase_adjust' route_name, '成本调整' title, 'POST' method, '/api/procurement/adjustments' url, 'biz:purchase:adjust' code, 9 sort
    UNION ALL SELECT 'ApiPurchase_reverse','冲销采购入库','POST','/api/procurement/receipts/{id}/reverse','biz:purchase:reverse',10
) x JOIN sys_permission p ON p.code = CONVERT(x.code USING utf8mb4) COLLATE utf8mb4_general_ci AND p.deleted_at IS NULL;

INSERT INTO sys_permission_dependency(permission_id,required_id,create_by)
SELECT p.id,q.id,@operator_id FROM (
    SELECT 'biz:purchase:supplier' own_code, 'biz:purchase:query' required_code
    UNION ALL SELECT 'biz:purchase:channel' own_code, 'biz:purchase:query' required_code
    UNION ALL SELECT 'biz:purchase:order' own_code, 'biz:purchase:query' required_code
    UNION ALL SELECT 'biz:purchase:close' own_code, 'biz:purchase:query' required_code
    UNION ALL SELECT 'biz:purchase:receive' own_code, 'biz:purchase:query' required_code
    UNION ALL SELECT 'biz:purchase:return' own_code, 'biz:purchase:query' required_code
    UNION ALL SELECT 'biz:purchase:settle' own_code, 'biz:purchase:query' required_code
    UNION ALL SELECT 'biz:purchase:reverse' own_code, 'biz:purchase:query' required_code
    UNION ALL SELECT 'biz:purchase:adjust' own_code, 'biz:purchase:query' required_code
    UNION ALL SELECT 'biz:purchase:query' own_code, 'biz:product:query' required_code
) d JOIN sys_permission p ON p.code = CONVERT(d.own_code USING utf8mb4) COLLATE utf8mb4_general_ci AND p.deleted_at IS NULL
JOIN sys_permission q ON q.code = CONVERT(d.required_code USING utf8mb4) COLLATE utf8mb4_general_ci AND q.deleted_at IS NULL;

INSERT INTO sys_role_permission_relation(role_id,permission_id,create_by)
SELECT @admin_role_id,id,@operator_id FROM sys_permission WHERE deleted_at IS NULL AND code IN ('biz:purchase:query', 'biz:purchase:supplier', 'biz:purchase:channel', 'biz:purchase:order', 'biz:purchase:close', 'biz:purchase:receive', 'biz:purchase:return', 'biz:purchase:settle', 'biz:purchase:adjust', 'biz:purchase:reverse');
