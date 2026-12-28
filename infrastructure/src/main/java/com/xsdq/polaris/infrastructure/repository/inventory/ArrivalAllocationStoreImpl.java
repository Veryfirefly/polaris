package com.xsdq.polaris.infrastructure.repository.inventory;

import com.xsdq.polaris.application.inventory.dto.ArrivalAllocationDTO;
import com.xsdq.polaris.application.inventory.port.ArrivalAllocationStore;
import com.xsdq.polaris.application.transaction.ParticipatingWriteTransaction;
import com.xsdq.polaris.infrastructure.mapper.InventoryMapper;

import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public class ArrivalAllocationStoreImpl implements ArrivalAllocationStore {
    private final InventoryMapper db;

    public ArrivalAllocationStoreImpl(InventoryMapper db) {
        this.db = db;
    }

    @Override
    public BigDecimal pending(Long line, Long reservation) {
        return db.pending(line, reservation);
    }

    @Override
    public int link(long line, long hold, BigDecimal qty, long user) {
        return db.link(line, hold, qty, user);
    }

    @Override
    @ParticipatingWriteTransaction
    public List<ArrivalAllocationDTO> links(long line) {
        return db.links(line);
    }

    @Override
    public int deliver(long id, BigDecimal qty, boolean close) {
        return db.deliver(id, qty, close);
    }

    @Override
    public int unlink(long hold) {
        return db.unlink(hold);
    }
}
