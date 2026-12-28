package com.xsdq.polaris.infrastructure.repository.inventory;

import com.xsdq.polaris.application.inventory.command.count.StartStockCountCommand;
import com.xsdq.polaris.application.inventory.dto.StockCountSnapshotDTO;
import com.xsdq.polaris.application.inventory.port.StockCountStore;
import com.xsdq.polaris.application.transaction.ParticipatingWriteTransaction;
import com.xsdq.polaris.infrastructure.mapper.InventoryMapper;

import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Repository
public class StockCountStoreImpl implements StockCountStore {
    private final InventoryMapper db;

    public StockCountStoreImpl(InventoryMapper db) {
        this.db = db;
    }

    @Override
    public int countStart(StartStockCountCommand c, long user) {
        return db.countStart(c, user);
    }

    @Override
    @ParticipatingWriteTransaction
    public StockCountSnapshotDTO snapshot(long id) {
        return db.snapshot(id);
    }

    @Override
    public int countFinish(
            long id,
            BigDecimal expected,
            BigDecimal actual,
            LocalDateTime at,
            String reason,
            long user) {
        return db.countFinish(id, expected, actual, at, reason, user);
    }

    @Override
    public BigDecimal delta(StockCountSnapshotDTO b, LocalDateTime at) {
        return db.delta(b, at);
    }
}
