package com.xsdq.polaris.application.procurement.command;

import java.math.BigDecimal;

public record AdjustPurchaseCostCommand(
        String code, long batchId, BigDecimal amount, String reason) {}
