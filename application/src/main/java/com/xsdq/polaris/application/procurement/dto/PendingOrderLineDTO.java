package com.xsdq.polaris.application.procurement.dto;

import java.math.BigDecimal;

public record PendingOrderLineDTO(
        long id,
        long skuId,
        String unitName,
        BigDecimal factor,
        BigDecimal price,
        BigDecimal qty,
        BigDecimal received) {}
