package com.xsdq.polaris.application.inventory.assembler;

import com.xsdq.polaris.application.inventory.command.opening.OpeningStockCommand;
import com.xsdq.polaris.application.product.contract.sku.SkuSnapshot;
import com.xsdq.polaris.domain.inventory.model.defect.Defect;
import com.xsdq.polaris.domain.inventory.model.stock.StockPolicy;
import com.xsdq.polaris.domain.inventory.repository.StockRepository.Source;

import java.math.BigDecimal;

public final class InventoryAssembler {
    private InventoryAssembler() {}

    public static StockPolicy toPolicy(SkuSnapshot sku) {
        return new StockPolicy(
                sku.sku(),
                sku.strategy(),
                sku.fractional(),
                sku.material(),
                sku.threshold(),
                sku.enabled(),
                sku.base());
    }

    public static Source openingSource(OpeningStockCommand row) {
        return new Source(
                "OPENING",
                null,
                row.supplierId(),
                row.channelId(),
                row.sourceDate(),
                row.estimated());
    }

    public static Defect openingDefect(OpeningStockCommand row, BigDecimal amount) {
        return new Defect(0, row.skuId(), null, row.supplierId(), row.qty(), amount, "STORE");
    }
}
