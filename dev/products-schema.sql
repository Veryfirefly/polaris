-- 商品档案，分类及品牌为独立资料，价格存人民币元。
CREATE TABLE biz_prd_category (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(64) NOT NULL UNIQUE,
  parent_id BIGINT NULL, enabled BOOLEAN NOT NULL DEFAULT TRUE,
  FOREIGN KEY (parent_id) REFERENCES biz_prd_category(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE biz_prd_brand (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(64) NOT NULL UNIQUE,
  enabled BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE biz_prd_spu (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(96) NOT NULL, category_id BIGINT NOT NULL, brand_id BIGINT NULL,
  kind ENUM('GOODS','SERVICE') NOT NULL,
  strategy ENUM('FIFO','BATCH') NULL,
  version INT NOT NULL DEFAULT 1,
  FOREIGN KEY (category_id) REFERENCES biz_prd_category(id),
  FOREIGN KEY (brand_id) REFERENCES biz_prd_brand(id),
  CHECK ((kind = 'SERVICE') = (strategy IS NULL)),
  UNIQUE KEY uk_spu (category_id, name, brand_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE biz_prd_sku (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, spu_id BIGINT NOT NULL,
  code VARCHAR(40) NOT NULL UNIQUE, spec VARCHAR(160) NOT NULL,
  strategy ENUM('FIFO','BATCH') NULL, fractional BOOLEAN NOT NULL,
  track_material BOOLEAN NOT NULL, threshold DECIMAL(20,6) NULL,
  warranty_months INT NOT NULL DEFAULT 0, certificate BOOLEAN NOT NULL,
  enabled BOOLEAN NOT NULL DEFAULT TRUE, version INT NOT NULL DEFAULT 1,
  UNIQUE KEY uk_spec (spu_id,spec), FOREIGN KEY (spu_id) REFERENCES biz_prd_spu(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE biz_prd_unit (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, sku_id BIGINT NOT NULL, name VARCHAR(24) NOT NULL,
  factor DECIMAL(20,6) NOT NULL, price DECIMAL(18,4) NULL, base_unit BOOLEAN NOT NULL,
  deleted_at DATETIME(6), deleted_by BIGINT,
  active_key TINYINT GENERATED ALWAYS AS (IF(deleted_at IS NULL,1,NULL)) STORED,
  UNIQUE KEY uk_sku_unit (sku_id,name,active_key),
  CHECK (factor > 0 AND (price IS NULL OR price >= 0)),
  FOREIGN KEY (sku_id) REFERENCES biz_prd_sku(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE biz_prd_barcode (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, unit_id BIGINT NOT NULL, code VARCHAR(80) NOT NULL,
  deleted_at DATETIME(6), deleted_by BIGINT,
  active_key TINYINT GENERATED ALWAYS AS (IF(deleted_at IS NULL,1,NULL)) STORED,
  UNIQUE KEY uk_barcode (code,active_key),
  FOREIGN KEY (unit_id) REFERENCES biz_prd_unit(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
