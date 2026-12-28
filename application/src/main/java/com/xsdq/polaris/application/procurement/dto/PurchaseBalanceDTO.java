package com.xsdq.polaris.application.procurement.dto;

import java.math.BigDecimal;

public record PurchaseBalanceDTO(
        long id,
        long supplierId,
        long channelId,
        String code,
        BigDecimal amount,
        BigDecimal fee,
        BigDecimal allocated,
        BigDecimal receivedAmount,
        String state) {}
