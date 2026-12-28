package com.xsdq.polaris.application.inventory.command.reservation;

import java.math.BigDecimal;

public record AllocateArrivalCommand(
        String code,
        long skuId,
        BigDecimal qty,
        String reason,
        Long reservationId,
        Long orderLineId) {}
