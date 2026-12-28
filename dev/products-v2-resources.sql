-- 保留原有业务权限与接口 ID，只移动维护接口的父菜单。
SET @catalog = (SELECT id FROM sys_menu WHERE name='BusinessProductPage' AND deleted_at IS NULL);
SET @catalog_dir = (SELECT parent_id FROM sys_menu WHERE id=@catalog);
UPDATE sys_menu SET title='商品档案',icon_path=NULL WHERE id=@catalog;
UPDATE sys_permission SET name='维护商品规格' WHERE code='biz:product:edit' AND deleted_at IS NULL;
UPDATE sys_permission SET name='维护商品' WHERE code='biz:product:group' AND deleted_at IS NULL;
INSERT INTO sys_menu(parent_id,name,path,component,type,sort,title,builtin) VALUES
(@catalog_dir,'ProductCategory','/products/categories','business/catalog/Categories',1,2,'商品分类',1),
(@catalog_dir,'ProductBrand','/products/brands','business/catalog/Brands',1,3,'品牌管理',1);
SET @cat = (SELECT id FROM sys_menu WHERE name='ProductCategory' AND deleted_at IS NULL);
SET @brand = (SELECT id FROM sys_menu WHERE name='ProductBrand' AND deleted_at IS NULL);
UPDATE sys_menu SET parent_id=@cat WHERE name='ApiProduct_category' AND deleted_at IS NULL;
UPDATE sys_menu SET parent_id=@brand WHERE name='ApiProduct_brand' AND deleted_at IS NULL;

INSERT INTO sys_permission(name,code,builtin) VALUES
('修改零售价','biz:product:price',1),('规格纠错','biz:product:correct',1),
('查看商品分类','biz:product:categories',1),('查看品牌','biz:product:brands',1),
('维护属性库','biz:product:attribute',1),('维护属性模板','biz:product:template',1);

INSERT INTO sys_menu(parent_id,name,title,type,method,url,permission_id,sort,builtin)
SELECT a.page_id,CONCAT('ApiProduct_',a.action),p.name,2,a.verb,CONCAT('/api/products/',a.endpoint),p.id,a.seq,1 FROM (
 SELECT @catalog page_id,'price' action,'POST' verb,'price' endpoint,7 seq
 UNION ALL SELECT @catalog,'correct','POST','corrections',8
 UNION ALL SELECT @cat,'categories','GET','categories',1
 UNION ALL SELECT @brand,'brands','GET','brands',1
 UNION ALL SELECT @cat,'attribute','POST','attributes',5
 UNION ALL SELECT @cat,'template','POST','templates',6
) a JOIN sys_permission p ON p.code=CONVERT(CONCAT('biz:product:',a.action) USING utf8mb4) COLLATE utf8mb4_general_ci AND p.deleted_at IS NULL;

INSERT INTO sys_permission_dependency(permission_id,required_id,create_by)
SELECT p.id,q.id,@operator_id FROM (
 SELECT 'price' action,'query' needed
 UNION ALL SELECT 'correct','query'
 UNION ALL SELECT 'categories','query'
 UNION ALL SELECT 'brands','query'
 UNION ALL SELECT 'attribute','categories'
 UNION ALL SELECT 'template','categories'
 UNION ALL SELECT 'category','categories'
 UNION ALL SELECT 'brand','brands'
) d JOIN sys_permission p ON p.code=CONVERT(CONCAT('biz:product:',d.action) USING utf8mb4) COLLATE utf8mb4_general_ci AND p.deleted_at IS NULL
 JOIN sys_permission q ON q.code=CONVERT(CONCAT('biz:product:',d.needed) USING utf8mb4) COLLATE utf8mb4_general_ci AND q.deleted_at IS NULL;
INSERT INTO sys_role_permission_relation(role_id,permission_id,create_by)
SELECT @admin_role_id,id,@operator_id FROM sys_permission WHERE deleted_at IS NULL AND code IN
 ('biz:product:price','biz:product:correct','biz:product:categories','biz:product:brands','biz:product:attribute','biz:product:template');
