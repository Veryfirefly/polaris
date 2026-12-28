package com.xsdq.polaris.application.inventory.dto;

import java.math.BigDecimal;

public record StockFlowDTO(
        long id,
        long batchId,
        Long materialId,
        String action,
        String referenceNo,
        BigDecimal qty,
        BigDecimal cost,
        long latest,
        boolean reversed) {}
