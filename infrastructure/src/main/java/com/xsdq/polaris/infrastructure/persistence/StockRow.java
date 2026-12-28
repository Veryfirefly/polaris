package com.xsdq.polaris.infrastructure.persistence;

import com.xsdq.polaris.domain.inventory.model.batch.Batch;
import com.xsdq.polaris.domain.inventory.model.batch.BatchId;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.math.BigDecimal;

public record StockRow(
        long id,
        long skuId,
        BigDecimal originalQty,
        BigDecimal qty,
        BigDecimal cost,
        BigDecimal totalCost,
        BigDecimal reserved) {
    public record Policy(
            long id,
            String strategy,
            boolean fractional,
            boolean material,
            BigDecimal threshold,
            boolean enabled,
            String base) {}

    public Batch toBatch() {
        return new Batch(
                new BatchId(id), new SkuId(skuId), originalQty, qty, cost, totalCost, reserved);
    }
}
