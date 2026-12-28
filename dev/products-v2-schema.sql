-- 适用于空商品档案。先创建 005 至 007 的基础表，再运行一次。
CREATE TABLE biz_prd_catalog_lock (id TINYINT PRIMARY KEY) ENGINE=InnoDB;
INSERT INTO biz_prd_catalog_lock VALUES(1);

CREATE TABLE biz_prd_attribute (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 attribute_key VARCHAR(48) CHARACTER SET ascii COLLATE ascii_bin NOT NULL UNIQUE,
 name VARCHAR(64) NOT NULL UNIQUE, payload JSON NOT NULL, version INT NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE biz_prd_template (
 category_id BIGINT PRIMARY KEY, payload JSON NOT NULL, version INT NOT NULL DEFAULT 1,
 FOREIGN KEY(category_id) REFERENCES biz_prd_category(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 一个 SPU 下的属性定义引用、参数值和规格值随 SPU 乐观锁整体验证及更新。
CREATE TABLE biz_prd_profile (
 spu_id BIGINT PRIMARY KEY, payload JSON NOT NULL,
 FOREIGN KEY(spu_id) REFERENCES biz_prd_spu(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE biz_prd_correction (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, sku_id BIGINT NOT NULL, operator_id BIGINT NOT NULL,
 reason VARCHAR(255) NOT NULL, before_profile JSON NOT NULL, after_profile JSON NOT NULL,
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 KEY idx_sku_time(sku_id,created_at), FOREIGN KEY(sku_id) REFERENCES biz_prd_sku(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 规格唯一性由锁定 SPU 后的结构化组合保证，显示文本不再充当标识。
ALTER TABLE biz_prd_sku ADD KEY idx_sku_spu(spu_id);
ALTER TABLE biz_prd_sku DROP INDEX uk_spec, MODIFY spec VARCHAR(2048) NOT NULL;
ALTER TABLE biz_prd_unit ADD CONSTRAINT chk_positive_retail CHECK ((base_unit=0 OR price IS NOT NULL) AND (price IS NULL OR price>0));
ALTER TABLE biz_pur_order_line ADD product_snapshot TEXT NOT NULL;
ALTER TABLE biz_pur_receipt_line ADD product_snapshot TEXT NOT NULL;
ALTER TABLE biz_inv_flow ADD product_snapshot TEXT NOT NULL;
ALTER TABLE biz_inv_count ADD product_snapshot TEXT NOT NULL, ADD KEY idx_count_sku(sku_id);
ALTER TABLE biz_inv_reservation ADD product_snapshot TEXT NOT NULL;
ALTER TABLE biz_inv_defect ADD product_snapshot TEXT NOT NULL;
