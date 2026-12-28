CREATE TABLE biz_inv_operation (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, code VARCHAR(64) NOT NULL UNIQUE, action VARCHAR(32) NOT NULL,
  reference_no VARCHAR(96) NOT NULL, operator_id BIGINT NOT NULL, reason VARCHAR(255),
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), KEY idx_reference(reference_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE biz_inv_reservation (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, code VARCHAR(64) NOT NULL UNIQUE,
  business_type VARCHAR(20) NOT NULL, reference_no VARCHAR(96) NOT NULL, sku_id BIGINT NOT NULL, batch_id BIGINT, material_id BIGINT,
  requested DECIMAL(20,6) NOT NULL, held DECIMAL(20,6) NOT NULL, used DECIMAL(20,6) NOT NULL DEFAULT 0,
  released DECIMAL(20,6) NOT NULL DEFAULT 0, needed_at DATETIME(6), expires_at DATETIME(6), paid BOOLEAN NOT NULL,
  state VARCHAR(16) NOT NULL, operator_id BIGINT NOT NULL, created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  CHECK (held >= 0 AND used >= 0 AND released >= 0 AND held+used+released <= requested),
  KEY idx_demand (sku_id,state,needed_at), KEY idx_expiry (state,expires_at), KEY idx_reference (reference_no),
  FOREIGN KEY (sku_id) REFERENCES biz_prd_sku(id), FOREIGN KEY (batch_id) REFERENCES biz_inv_batch(id),
  FOREIGN KEY (material_id) REFERENCES biz_inv_material(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE biz_inv_allocation (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, reservation_id BIGINT NOT NULL, order_line_id BIGINT NOT NULL,
  qty DECIMAL(20,6) NOT NULL, delivered DECIMAL(20,6) NOT NULL DEFAULT 0,
  closed BOOLEAN NOT NULL DEFAULT FALSE, operator_id BIGINT NOT NULL,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  FOREIGN KEY(reservation_id) REFERENCES biz_inv_reservation(id),
  FOREIGN KEY(order_line_id) REFERENCES biz_pur_order_line(id), CHECK(delivered BETWEEN 0 AND qty)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE biz_inv_count (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, code VARCHAR(64) NOT NULL, sku_id BIGINT NOT NULL,
  batch_id BIGINT, material_id BIGINT, snapshot DECIMAL(20,6) NOT NULL, snapshot_flow BIGINT NOT NULL, defect_id BIGINT,
  actual DECIMAL(20,6), expected DECIMAL(20,6), counted_at DATETIME(6), reason VARCHAR(255),
  state VARCHAR(16) NOT NULL, operator_id BIGINT NOT NULL, created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  KEY idx_count(code), FOREIGN KEY (batch_id) REFERENCES biz_inv_batch(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE biz_inv_defect (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, code VARCHAR(64) NOT NULL UNIQUE, sku_id BIGINT NOT NULL,
  batch_id BIGINT, supplier_id BIGINT, source VARCHAR(20) NOT NULL, reference_no VARCHAR(96) NOT NULL,
  qty DECIMAL(20,6) NOT NULL, cost DECIMAL(18,2) NOT NULL, state VARCHAR(24) NOT NULL, reason VARCHAR(255) NOT NULL,
  operator_id BIGINT NOT NULL, created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  KEY idx_defect (supplier_id,sku_id,state), FOREIGN KEY(sku_id) REFERENCES biz_prd_sku(id),
  FOREIGN KEY(batch_id) REFERENCES biz_inv_batch(id), FOREIGN KEY(supplier_id) REFERENCES biz_pur_supplier(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE biz_inv_notice (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, reference_no VARCHAR(96) NOT NULL,
  recipient_id BIGINT NOT NULL, message VARCHAR(255) NOT NULL, created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  KEY idx_recipient(recipient_id,created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE biz_inv_defect_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, defect_id BIGINT NOT NULL, action VARCHAR(24) NOT NULL, qty DECIMAL(20,6) NOT NULL,
  amount DECIMAL(18,2) NOT NULL, reason VARCHAR(255) NOT NULL, operator_id BIGINT NOT NULL,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  FOREIGN KEY(defect_id) REFERENCES biz_inv_defect(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE biz_inv_reversal (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, original_flow_id BIGINT NOT NULL UNIQUE, operation_id BIGINT NOT NULL,
  FOREIGN KEY(original_flow_id) REFERENCES biz_inv_flow(id), FOREIGN KEY(operation_id) REFERENCES biz_inv_operation(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
