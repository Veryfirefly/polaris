package com.xsdq.polaris.application.procurement.command.settlement;

import java.math.BigDecimal;

public record SettlePurchaseReturnCommand(
        String code,
        long returnId,
        BigDecimal amount,
        String method,
        boolean finish,
        String reason) {}
