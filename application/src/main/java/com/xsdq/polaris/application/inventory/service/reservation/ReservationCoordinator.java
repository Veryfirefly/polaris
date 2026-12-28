package com.xsdq.polaris.application.inventory.service.reservation;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import static java.math.BigDecimal.ZERO;

import com.xsdq.polaris.application.inventory.port.ReservationStore;
import com.xsdq.polaris.application.transaction.ParticipatingWriteTransaction;
import com.xsdq.polaris.domain.inventory.model.batch.BatchId;
import com.xsdq.polaris.domain.inventory.model.reservation.Reservation;
import com.xsdq.polaris.domain.inventory.model.stock.StockPolicy;
import com.xsdq.polaris.domain.inventory.repository.StockRepository;

import java.math.BigDecimal;

public class ReservationCoordinator {
    private final ReservationStore reservationStore;
    private final StockRepository stock;

    public ReservationCoordinator(ReservationStore reservationStore, StockRepository stock) {
        this.reservationStore = reservationStore;
        this.stock = stock;
    }

    @ParticipatingWriteTransaction
    public Reservation active(long id, StockPolicy rule) {
        return loadActive(id, rule);
    }

    private Reservation loadActive(long id, StockPolicy rule) {
        var reservation = reservationStore.hold(id);
        require(
                reservation != null
                        && reservation.skuId() == rule.sku().value()
                        && "OPEN".equals(reservation.state()),
                "预占与商品不匹配或已结束");
        return reservation;
    }

    @ParticipatingWriteTransaction
    public void physical(Reservation reservation, BigDecimal change) {
        updatePhysical(reservation, change);
    }

    private void updatePhysical(Reservation reservation, BigDecimal change) {
        if (change.signum() == 0 || reservation.batchId() == null) return;
        var batch = stock.get(new BatchId(reservation.batchId()));
        require(batch.sku().value() == reservation.skuId(), "批次归属错误");
        stock.reserve(batch.reserve(change));
        if (reservation.materialId() != null) {
            var material =
                    stock.materials(batch.sku()).stream()
                            .filter(
                                    x ->
                                            x.id() == reservation.materialId()
                                                    && x.batch() == reservation.batchId())
                            .findFirst()
                            .orElseThrow(() -> new IllegalArgumentException("预留材料不存在"));
            stock.update(material.change(ZERO, change));
        }
    }

    @ParticipatingWriteTransaction
    public Reservation consume(long id, StockPolicy rule, BigDecimal qty, String ref) {
        var reservation = loadActive(id, rule);
        var next = reservation.consume(qty, ref);
        updatePhysical(reservation, qty.negate());
        reservationStore.changeHold(next);
        return reservation;
    }

    @ParticipatingWriteTransaction
    public void replenish(
            Reservation reservation, long batchId, Long material, BigDecimal quantity) {
        var arrival = reservation.replenish(batchId, material, quantity);
        if (arrival.additional() != null) {
            reservationStore.changeHold(arrival.original());
            updatePhysical(arrival.additional(), quantity);
            reservationStore.saveHold(arrival.additional());
        } else {
            updatePhysical(arrival.original(), quantity);
            reservationStore.changeHold(arrival.original());
        }
    }
}
