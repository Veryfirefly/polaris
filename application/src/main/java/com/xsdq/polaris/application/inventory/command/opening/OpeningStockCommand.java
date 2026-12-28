package com.xsdq.polaris.application.inventory.command.opening;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record OpeningStockCommand(
        String code,
        long skuId,
        BigDecimal qty,
        BigDecimal unitCost,
        boolean estimated,
        Long supplierId,
        Long channelId,
        LocalDate sourceDate,
        List<BigDecimal> lengths,
        boolean defective,
        String reason) {}
