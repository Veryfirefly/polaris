package com.xsdq.polaris.application.inventory.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record StockCountSnapshotDTO(
        long id,
        String code,
        long skuId,
        Long batchId,
        Long materialId,
        Long defectId,
        BigDecimal snapshot,
        long snapshotFlow,
        LocalDateTime createdAt,
        String state) {}
