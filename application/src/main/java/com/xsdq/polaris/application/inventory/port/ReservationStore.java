package com.xsdq.polaris.application.inventory.port;

import com.xsdq.polaris.domain.inventory.model.reservation.Reservation;

import java.math.BigDecimal;
import java.util.List;

public interface ReservationStore {
    BigDecimal floating(long sku);

    int saveHold(Reservation r);

    Reservation hold(long id);

    int changeHold(Reservation r);

    List<Long> due();

    List<Long> conflicts(long sku, Long batch, Long material);
}
