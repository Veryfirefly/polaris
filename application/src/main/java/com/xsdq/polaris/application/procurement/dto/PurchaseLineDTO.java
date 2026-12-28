package com.xsdq.polaris.application.procurement.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record PurchaseLineDTO(
        Long orderLineId,
        long skuId,
        String unit,
        BigDecimal qty,
        BigDecimal price,
        BigDecimal actual,
        BigDecimal fee,
        List<BigDecimal> lengths,
        Integer warrantyMonths,
        LocalDate warrantyStart,
        Map<Long, BigDecimal> distribution,
        String distributionReason) {}
