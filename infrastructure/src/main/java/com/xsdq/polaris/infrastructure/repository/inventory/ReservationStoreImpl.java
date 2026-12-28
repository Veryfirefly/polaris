package com.xsdq.polaris.infrastructure.repository.inventory;

import com.xsdq.polaris.application.inventory.port.ReservationStore;
import com.xsdq.polaris.application.transaction.ParticipatingWriteTransaction;
import com.xsdq.polaris.domain.inventory.model.reservation.Reservation;
import com.xsdq.polaris.infrastructure.mapper.InventoryMapper;

import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public class ReservationStoreImpl implements ReservationStore {
    private final InventoryMapper db;

    public ReservationStoreImpl(InventoryMapper db) {
        this.db = db;
    }

    @Override
    public BigDecimal floating(long sku) {
        return db.floating(sku);
    }

    @Override
    public int saveHold(Reservation r) {
        return db.saveHold(r);
    }

    @Override
    @ParticipatingWriteTransaction
    public Reservation hold(long id) {
        return db.hold(id);
    }

    @Override
    public int changeHold(Reservation r) {
        return db.changeHold(r);
    }

    @Override
    public List<Long> due() {
        return db.due();
    }

    @Override
    public List<Long> conflicts(long sku, Long batch, Long material) {
        return db.conflicts(sku, batch, material);
    }
}
