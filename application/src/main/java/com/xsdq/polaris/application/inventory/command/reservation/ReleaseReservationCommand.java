package com.xsdq.polaris.application.inventory.command.reservation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReleaseReservationCommand(
        String code,
        long skuId,
        BigDecimal qty,
        String reason,
        Long reservationId,
        LocalDateTime expiresAt,
        boolean cancel) {}
