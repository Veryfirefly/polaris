package com.xsdq.polaris.infrastructure.repository.inventory;

import com.xsdq.polaris.application.inventory.dto.StockFlowDTO;
import com.xsdq.polaris.application.inventory.port.StockOperationStore;
import com.xsdq.polaris.infrastructure.mapper.InventoryMapper;

import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public class StockOperationStoreImpl implements StockOperationStore {
    private final InventoryMapper db;

    public StockOperationStoreImpl(InventoryMapper db) {
        this.db = db;
    }

    @Override
    public int claim(String code, String action, String ref, long user, String reason) {
        return db.claim(code, action, ref, user, reason);
    }

    @Override
    public boolean used(String code) {
        return db.used(code);
    }

    @Override
    public LocalDateTime now() {
        return db.now();
    }

    @Override
    public StockFlowDTO flow(long id) {
        return db.flow(id);
    }

    @Override
    public int reverse(long id, String code) {
        return db.reverse(id, code);
    }

    @Override
    public Long source(long batchId) {
        return db.source(batchId);
    }

    @Override
    public List<Long> openingFlows(String code) {
        return db.openingFlows(code);
    }

    @Override
    public boolean affected(long batchId, Long line) {
        return db.affected(batchId, line);
    }
}
