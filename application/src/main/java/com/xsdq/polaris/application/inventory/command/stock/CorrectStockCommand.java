package com.xsdq.polaris.application.inventory.command.stock;

import java.math.BigDecimal;

public record CorrectStockCommand(
        String code,
        long skuId,
        Long batchId,
        Long materialId,
        BigDecimal qty,
        String reason,
        BigDecimal unitCost,
        String action) {}
