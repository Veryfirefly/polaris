package com.xsdq.polaris.application.procurement.dto;

import java.math.BigDecimal;

public record ReceivedLineDTO(
        long skuId,
        long batchId,
        long flowId,
        Long orderId,
        Long orderLineId,
        BigDecimal qty,
        BigDecimal subtotal,
        BigDecimal orderFee,
        String code) {}
