package com.xsdq.polaris.application.inventory.command.defect;

import java.math.BigDecimal;

public record ResolveDefectCommand(
        String code,
        long skuId,
        String reason,
        BigDecimal unitCost,
        Long supplierId,
        String action) {}
