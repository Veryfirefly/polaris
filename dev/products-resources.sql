-- 商品中心导航、API、依赖及首次授权
INSERT INTO sys_permission (name, code, builtin) VALUES
    ('商品档案', 'biz:product:query', 1),
    ('维护商品', 'biz:product:edit', 1),
    ('维护商品款式', 'biz:product:group', 1),
    ('维护商品分类', 'biz:product:category', 1),
    ('维护品牌', 'biz:product:brand', 1),
    ('生成商品标签', 'biz:product:label', 1);

INSERT INTO sys_menu(parent_id,name,path,redirect,type,sort,icon_path,title,builtin)
VALUES (0,'BusinessProduct','/products','/products/catalog',0,3,'appstore','商品中心',1);
SET @directory_id = LAST_INSERT_ID();
INSERT INTO sys_menu(parent_id,name,path,component,type,sort,icon_path,title,builtin)
VALUES (@directory_id,'BusinessProductPage','/products/catalog','business/catalog/index',1,1,'appstore','商品目录',1);
SET @page_id = LAST_INSERT_ID();

INSERT INTO sys_menu(parent_id,name,title,type,method,url,permission_id,sort,builtin)
SELECT @page_id, x.route_name,x.title,2,x.method,x.url,p.id,x.sort,1 FROM (
    SELECT 'ApiProduct_query' route_name, '商品档案' title, 'GET' method, '/api/products' url, 'biz:product:query' code, 1 sort
    UNION ALL SELECT 'ApiProduct_edit' route_name, '维护商品' title, 'POST' method, '/api/products/sku' url, 'biz:product:edit' code, 2 sort
    UNION ALL SELECT 'ApiProduct_group' route_name, '维护商品款式' title, 'POST' method, '/api/products/spu' url, 'biz:product:group' code, 3 sort
    UNION ALL SELECT 'ApiProduct_category' route_name, '维护商品分类' title, 'POST' method, '/api/products/categories' url, 'biz:product:category' code, 4 sort
    UNION ALL SELECT 'ApiProduct_brand' route_name, '维护品牌' title, 'POST' method, '/api/products/brands' url, 'biz:product:brand' code, 5 sort
    UNION ALL SELECT 'ApiProduct_label' route_name, '生成商品标签' title, 'GET' method, '/api/products/labels/{id}' url, 'biz:product:label' code, 6 sort
) x JOIN sys_permission p ON p.code = CONVERT(x.code USING utf8mb4) COLLATE utf8mb4_general_ci AND p.deleted_at IS NULL;

INSERT INTO sys_permission_dependency(permission_id,required_id,create_by)
SELECT p.id,q.id,@operator_id FROM (
    SELECT 'biz:product:edit' own_code, 'biz:product:query' required_code
    UNION ALL SELECT 'biz:product:group' own_code, 'biz:product:query' required_code
    UNION ALL SELECT 'biz:product:category' own_code, 'biz:product:query' required_code
    UNION ALL SELECT 'biz:product:brand' own_code, 'biz:product:query' required_code
    UNION ALL SELECT 'biz:product:label' own_code, 'biz:product:query' required_code
) d JOIN sys_permission p ON p.code = CONVERT(d.own_code USING utf8mb4) COLLATE utf8mb4_general_ci AND p.deleted_at IS NULL
JOIN sys_permission q ON q.code = CONVERT(d.required_code USING utf8mb4) COLLATE utf8mb4_general_ci AND q.deleted_at IS NULL;

INSERT INTO sys_role_permission_relation(role_id,permission_id,create_by)
SELECT @admin_role_id,id,@operator_id FROM sys_permission WHERE deleted_at IS NULL AND code IN ('biz:product:query', 'biz:product:edit', 'biz:product:group', 'biz:product:category', 'biz:product:brand', 'biz:product:label');
