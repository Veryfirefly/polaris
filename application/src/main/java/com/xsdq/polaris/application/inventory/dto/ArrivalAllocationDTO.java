package com.xsdq.polaris.application.inventory.dto;

import java.math.BigDecimal;

public record ArrivalAllocationDTO(
        long id, long reservationId, BigDecimal remaining, long operatorId) {}
