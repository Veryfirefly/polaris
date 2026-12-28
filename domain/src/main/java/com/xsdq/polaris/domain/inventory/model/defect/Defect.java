package com.xsdq.polaris.domain.inventory.model.defect;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Set;

public record Defect(
        long id,
        long skuId,
        Long batchId,
        Long supplierId,
        BigDecimal qty,
        BigDecimal cost,
        String state) {
    public boolean active() {
        return Set.of("STORE", "REPAIR", "SENT").contains(state);
    }

    public Defect resolve(String action) {
        require(active() && !state.equals(action), "不良品已处理或状态未改变");
        require(
                action != null
                        && Set.of(
                                        "STORE",
                                        "REPAIR",
                                        "SENT",
                                        "RESTORE",
                                        "REPLACED",
                                        "REFUNDED",
                                        "LOSS")
                                .contains(action),
                "处置方式无效");
        if ("SENT".equals(action)) require(supplierId != null, "交付前请先确认供应商");
        return new Defect(id, skuId, batchId, supplierId, qty, cost, action);
    }

    public Defect withSupplier(Long supplier) {
        if (supplierId != null || supplier == null) return this;
        return new Defect(id, skuId, batchId, supplier, qty, cost, state);
    }

    public boolean inStore() {
        return "STORE".equals(state);
    }

    public Defect reconcileCount(BigDecimal actual) {
        require(inStore(), "不良品已流转，请重新盘点");
        require(actual != null && actual.signum() >= 0, "实盘数量不能为负");
        var value = cost.multiply(actual).divide(qty, 2, RoundingMode.HALF_UP);
        return new Defect(
                id,
                skuId,
                batchId,
                supplierId,
                actual,
                value,
                actual.signum() == 0 ? "LOSS" : "STORE");
    }
}
