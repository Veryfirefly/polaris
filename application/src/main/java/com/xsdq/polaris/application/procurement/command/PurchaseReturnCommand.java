package com.xsdq.polaris.application.procurement.command;

import java.math.BigDecimal;

public record PurchaseReturnCommand(
        String code,
        long batchId,
        Long materialId,
        BigDecimal qty,
        BigDecimal agreed,
        BigDecimal fee,
        String reason) {}
