package com.xsdq.polaris.application.inventory.command.reservation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReserveStockCommand(
        String code,
        long skuId,
        Long batchId,
        Long materialId,
        BigDecimal qty,
        String referenceNo,
        String reason,
        String businessType,
        LocalDateTime neededAt,
        LocalDateTime expiresAt,
        boolean paid) {}
