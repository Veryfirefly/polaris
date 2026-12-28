package com.xsdq.polaris.application.inventory.command.count;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ConfirmStockCountCommand(
        BigDecimal actual,
        LocalDateTime countedAt,
        String reason,
        BigDecimal unitCost,
        boolean releaseConflicts) {}
