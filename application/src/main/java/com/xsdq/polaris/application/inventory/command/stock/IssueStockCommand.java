package com.xsdq.polaris.application.inventory.command.stock;

import java.math.BigDecimal;

public record IssueStockCommand(
        String code,
        long skuId,
        Long batchId,
        Long materialId,
        BigDecimal qty,
        String referenceNo,
        String reason,
        Long reservationId) {}
