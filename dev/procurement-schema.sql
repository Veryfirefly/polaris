CREATE TABLE biz_pur_supplier (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(96) NOT NULL UNIQUE,
  contact VARCHAR(64), phone VARCHAR(32), enabled BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE biz_pur_channel (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(96) NOT NULL UNIQUE, enabled BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE biz_pur_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, code VARCHAR(64) NOT NULL UNIQUE, supplier_id BIGINT NOT NULL,
  channel_id BIGINT NOT NULL, amount DECIMAL(18,2) NOT NULL, fee DECIMAL(18,2) NOT NULL,
  allocated DECIMAL(18,2) NOT NULL DEFAULT 0, received_amount DECIMAL(18,2) NOT NULL DEFAULT 0,
  state VARCHAR(20) NOT NULL, reason VARCHAR(255), operator_id BIGINT NOT NULL,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  FOREIGN KEY (supplier_id) REFERENCES biz_pur_supplier(id), FOREIGN KEY (channel_id) REFERENCES biz_pur_channel(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE biz_pur_order_line (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, order_id BIGINT NOT NULL, sku_id BIGINT NOT NULL,
  unit_name VARCHAR(24) NOT NULL, factor DECIMAL(20,6) NOT NULL,
  qty DECIMAL(20,6) NOT NULL, price DECIMAL(18,4) NOT NULL, received DECIMAL(20,6) NOT NULL DEFAULT 0,
  FOREIGN KEY (order_id) REFERENCES biz_pur_order(id), FOREIGN KEY (sku_id) REFERENCES biz_prd_sku(id),
  CHECK(qty > 0 AND received BETWEEN 0 AND qty)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE biz_pur_receipt (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, code VARCHAR(64) NOT NULL UNIQUE, order_id BIGINT,
  supplier_id BIGINT NOT NULL, channel_id BIGINT NOT NULL, order_fee DECIMAL(18,2) NOT NULL,
  fee DECIMAL(18,2) NOT NULL, operator_id BIGINT NOT NULL, created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  FOREIGN KEY (order_id) REFERENCES biz_pur_order(id),
  FOREIGN KEY (supplier_id) REFERENCES biz_pur_supplier(id), FOREIGN KEY (channel_id) REFERENCES biz_pur_channel(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE biz_pur_receipt_line (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, receipt_id BIGINT NOT NULL, order_line_id BIGINT,
  sku_id BIGINT NOT NULL, unit_name VARCHAR(24) NOT NULL, factor DECIMAL(20,6) NOT NULL,
  qty DECIMAL(20,6) NOT NULL, price DECIMAL(18,4) NOT NULL, actual DECIMAL(20,6) NOT NULL,
  order_fee DECIMAL(18,2) NOT NULL, fee DECIMAL(18,2) NOT NULL, cost DECIMAL(18,2) NOT NULL,
  warranty_months INT, warranty_start DATE,
  FOREIGN KEY (receipt_id) REFERENCES biz_pur_receipt(id), FOREIGN KEY (sku_id) REFERENCES biz_prd_sku(id),
  FOREIGN KEY (order_line_id) REFERENCES biz_pur_order_line(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE biz_inv_batch (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, code VARCHAR(48) NOT NULL UNIQUE,
  sku_id BIGINT NOT NULL, receipt_line_id BIGINT, source VARCHAR(24) NOT NULL,
  supplier_id BIGINT, channel_id BIGINT, source_date DATE, estimated BOOLEAN NOT NULL DEFAULT FALSE,
  original_qty DECIMAL(20,6) NOT NULL, original_cost DECIMAL(18,2) NOT NULL,
  qty DECIMAL(20,6) NOT NULL, cost DECIMAL(18,2) NOT NULL, total_cost DECIMAL(18,2) NOT NULL,
  reserved DECIMAL(20,6) NOT NULL DEFAULT 0, created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CHECK(qty >= reserved AND reserved >= 0 AND cost >= 0 AND total_cost >= 0),
  KEY idx_fifo(sku_id,created_at,id), FOREIGN KEY (sku_id) REFERENCES biz_prd_sku(id),
  FOREIGN KEY(receipt_line_id) REFERENCES biz_pur_receipt_line(id),
  FOREIGN KEY (supplier_id) REFERENCES biz_pur_supplier(id), FOREIGN KEY (channel_id) REFERENCES biz_pur_channel(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE biz_inv_material (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, code VARCHAR(48) NOT NULL UNIQUE, batch_id BIGINT NOT NULL,
  qty DECIMAL(20,6) NOT NULL, reserved DECIMAL(20,6) NOT NULL DEFAULT 0,
  CHECK(qty >= reserved AND reserved >= 0), FOREIGN KEY (batch_id) REFERENCES biz_inv_batch(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE biz_inv_flow (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, batch_id BIGINT NOT NULL, material_id BIGINT,
  action VARCHAR(32) NOT NULL, reference_no VARCHAR(96) NOT NULL,
  qty DECIMAL(20,6) NOT NULL, cost DECIMAL(18,2) NOT NULL, balance DECIMAL(20,6) NOT NULL,
  note VARCHAR(255), operator_id BIGINT NOT NULL, created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  KEY idx_flow_ref(reference_no), KEY idx_batch_time(batch_id,created_at),
  FOREIGN KEY(batch_id) REFERENCES biz_inv_batch(id), FOREIGN KEY(material_id) REFERENCES biz_inv_material(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE biz_pur_return (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, code VARCHAR(64) NOT NULL UNIQUE, batch_id BIGINT NOT NULL,
  qty DECIMAL(20,6) NOT NULL, cost DECIMAL(18,2) NOT NULL, agreed DECIMAL(18,2) NOT NULL, fee DECIMAL(18,2) NOT NULL,
  paid DECIMAL(18,2) NOT NULL DEFAULT 0, closed BOOLEAN NOT NULL DEFAULT FALSE,
  reason VARCHAR(255) NOT NULL, operator_id BIGINT NOT NULL, created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  FOREIGN KEY(batch_id) REFERENCES biz_inv_batch(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE biz_pur_settlement (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, code VARCHAR(64) NOT NULL UNIQUE, return_id BIGINT NOT NULL,
  amount DECIMAL(18,2) NOT NULL, method VARCHAR(20) NOT NULL, reason VARCHAR(255), operator_id BIGINT NOT NULL,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), FOREIGN KEY(return_id) REFERENCES biz_pur_return(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE biz_pur_adjustment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, code VARCHAR(64) NOT NULL UNIQUE, batch_id BIGINT NOT NULL,
  amount DECIMAL(18,2) NOT NULL, stock_delta DECIMAL(18,2) NOT NULL, issued_delta DECIMAL(18,2) NOT NULL,
  reason VARCHAR(255) NOT NULL, operator_id BIGINT NOT NULL, created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  FOREIGN KEY(batch_id) REFERENCES biz_inv_batch(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
