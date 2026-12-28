package com.xsdq.polaris.application.inventory.command.defect;

import java.math.BigDecimal;

public record ReportDefectCommand(
        String code,
        long skuId,
        Long batchId,
        Long materialId,
        BigDecimal qty,
        String referenceNo,
        String reason,
        BigDecimal unitCost,
        Long supplierId,
        String action) {}
