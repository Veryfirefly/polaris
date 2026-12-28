-- 库存管理导航、API、依赖及首次授权
INSERT INTO sys_permission (name, code, builtin) VALUES
    ('查询库存', 'biz:inventory:query', 1),
    ('查询库存成本', 'biz:inventory:cost', 1),
    ('导入预览', 'biz:inventory:preview', 1),
    ('期初入库', 'biz:inventory:open', 1),
    ('领料出库', 'biz:inventory:issue', 1),
    ('预占库存', 'biz:inventory:reserve', 1),
    ('释放库存', 'biz:inventory:release', 1),
    ('关联采购需求', 'biz:inventory:allocate', 1),
    ('启动盘点', 'biz:inventory:count', 1),
    ('确认盘点', 'biz:inventory:confirm', 1),
    ('登记不良品', 'biz:inventory:defect', 1),
    ('处置不良品', 'biz:inventory:resolve', 1),
    ('调整数量', 'biz:inventory:correct', 1),
    ('单据冲销', 'biz:inventory:reverse', 1);

INSERT INTO sys_menu(parent_id,name,path,redirect,type,sort,icon_path,title,builtin)
VALUES (0,'BusinessInventory','/inventory','/inventory/stock',0,5,'inbox','库存管理',1);
SET @directory_id = LAST_INSERT_ID();
INSERT INTO sys_menu(parent_id,name,path,component,type,sort,icon_path,title,builtin)
VALUES (@directory_id,'BusinessInventoryPage','/inventory/stock','business/stock/index',1,1,'inbox','库存业务',1);
SET @page_id = LAST_INSERT_ID();

INSERT INTO sys_menu(parent_id,name,title,type,method,url,permission_id,sort,builtin)
SELECT @page_id, x.route_name,x.title,2,x.method,x.url,p.id,x.sort,1 FROM (
    SELECT 'ApiInventory_query' route_name, '查询库存' title, 'GET' method, '/api/inventory' url, 'biz:inventory:query' code, 1 sort
    UNION ALL SELECT 'ApiInventory_cost' route_name, '查询库存成本' title, 'GET' method, '/api/inventory/costs' url, 'biz:inventory:cost' code, 2 sort
    UNION ALL SELECT 'ApiInventory_preview' route_name, '导入预览' title, 'POST' method, '/api/inventory/preview' url, 'biz:inventory:preview' code, 3 sort
    UNION ALL SELECT 'ApiInventory_open' route_name, '期初入库' title, 'POST' method, '/api/inventory/opening' url, 'biz:inventory:open' code, 4 sort
    UNION ALL SELECT 'ApiInventory_issue' route_name, '领料出库' title, 'POST' method, '/api/inventory/issues' url, 'biz:inventory:issue' code, 5 sort
    UNION ALL SELECT 'ApiInventory_reserve' route_name, '预占库存' title, 'POST' method, '/api/inventory/reservations' url, 'biz:inventory:reserve' code, 6 sort
    UNION ALL SELECT 'ApiInventory_release' route_name, '释放库存' title, 'POST' method, '/api/inventory/releases' url, 'biz:inventory:release' code, 7 sort
    UNION ALL SELECT 'ApiInventory_allocate' route_name, '关联采购需求' title, 'POST' method, '/api/inventory/allocations' url, 'biz:inventory:allocate' code, 8 sort
    UNION ALL SELECT 'ApiInventory_count' route_name, '启动盘点' title, 'POST' method, '/api/inventory/counts' url, 'biz:inventory:count' code, 9 sort
    UNION ALL SELECT 'ApiInventory_confirm' route_name, '确认盘点' title, 'POST' method, '/api/inventory/counts/{id}/confirm' url, 'biz:inventory:confirm' code, 10 sort
    UNION ALL SELECT 'ApiInventory_defect' route_name, '登记不良品' title, 'POST' method, '/api/inventory/defects' url, 'biz:inventory:defect' code, 11 sort
    UNION ALL SELECT 'ApiInventory_resolve' route_name, '处置不良品' title, 'POST' method, '/api/inventory/defects/{id}/resolve' url, 'biz:inventory:resolve' code, 12 sort
    UNION ALL SELECT 'ApiInventory_correct' route_name, '调整数量' title, 'POST' method, '/api/inventory/corrections' url, 'biz:inventory:correct' code, 13 sort
    UNION ALL SELECT 'ApiInventory_reverse' route_name, '单据冲销' title, 'POST' method, '/api/inventory/reversals' url, 'biz:inventory:reverse' code, 14 sort
    UNION ALL SELECT 'ApiInventory_countPreview','预览盘点表','POST','/api/inventory/counts/preview','biz:inventory:preview',15
    UNION ALL SELECT 'ApiInventory_countConfirm','批量确认盘点','POST','/api/inventory/counts/confirm','biz:inventory:confirm',16
) x JOIN sys_permission p ON p.code = CONVERT(x.code USING utf8mb4) COLLATE utf8mb4_general_ci AND p.deleted_at IS NULL;

INSERT INTO sys_permission_dependency(permission_id,required_id,create_by)
SELECT p.id,q.id,@operator_id FROM (
    SELECT 'biz:inventory:cost' own_code, 'biz:inventory:query' required_code
    UNION ALL SELECT 'biz:inventory:preview' own_code, 'biz:inventory:query' required_code
    UNION ALL SELECT 'biz:inventory:open' own_code, 'biz:inventory:query' required_code
    UNION ALL SELECT 'biz:inventory:issue' own_code, 'biz:inventory:query' required_code
    UNION ALL SELECT 'biz:inventory:reserve' own_code, 'biz:inventory:query' required_code
    UNION ALL SELECT 'biz:inventory:release' own_code, 'biz:inventory:query' required_code
    UNION ALL SELECT 'biz:inventory:allocate' own_code, 'biz:inventory:query' required_code
    UNION ALL SELECT 'biz:inventory:count' own_code, 'biz:inventory:query' required_code
    UNION ALL SELECT 'biz:inventory:confirm' own_code, 'biz:inventory:query' required_code
    UNION ALL SELECT 'biz:inventory:defect' own_code, 'biz:inventory:query' required_code
    UNION ALL SELECT 'biz:inventory:resolve' own_code, 'biz:inventory:query' required_code
    UNION ALL SELECT 'biz:inventory:correct' own_code, 'biz:inventory:query' required_code
    UNION ALL SELECT 'biz:inventory:reverse' own_code, 'biz:inventory:query' required_code
    UNION ALL SELECT 'biz:inventory:query' own_code, 'biz:product:query' required_code
    UNION ALL SELECT 'biz:inventory:open' own_code, 'biz:inventory:cost' required_code
    UNION ALL SELECT 'biz:inventory:confirm' own_code, 'biz:inventory:cost' required_code
    UNION ALL SELECT 'biz:inventory:correct' own_code, 'biz:inventory:cost' required_code
    UNION ALL SELECT 'biz:inventory:reverse' own_code, 'biz:inventory:cost' required_code
    UNION ALL SELECT 'biz:inventory:resolve' own_code, 'biz:inventory:cost' required_code
    UNION ALL SELECT 'biz:inventory:preview' own_code, 'biz:inventory:cost' required_code
    UNION ALL SELECT 'biz:inventory:defect' own_code, 'biz:inventory:cost' required_code
    UNION ALL SELECT 'biz:inventory:allocate' own_code, 'biz:purchase:query' required_code
) d JOIN sys_permission p ON p.code = CONVERT(d.own_code USING utf8mb4) COLLATE utf8mb4_general_ci AND p.deleted_at IS NULL
JOIN sys_permission q ON q.code = CONVERT(d.required_code USING utf8mb4) COLLATE utf8mb4_general_ci AND q.deleted_at IS NULL;

INSERT INTO sys_role_permission_relation(role_id,permission_id,create_by)
SELECT @admin_role_id,id,@operator_id FROM sys_permission WHERE deleted_at IS NULL AND code IN ('biz:inventory:query', 'biz:inventory:cost', 'biz:inventory:preview', 'biz:inventory:open', 'biz:inventory:issue', 'biz:inventory:reserve', 'biz:inventory:release', 'biz:inventory:allocate', 'biz:inventory:count', 'biz:inventory:confirm', 'biz:inventory:defect', 'biz:inventory:resolve', 'biz:inventory:correct', 'biz:inventory:reverse');
