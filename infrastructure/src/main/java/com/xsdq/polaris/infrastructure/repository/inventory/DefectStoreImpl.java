package com.xsdq.polaris.infrastructure.repository.inventory;

import com.xsdq.polaris.application.inventory.dto.StockCountSnapshotDTO;
import com.xsdq.polaris.application.inventory.port.DefectStore;
import com.xsdq.polaris.application.transaction.ParticipatingWriteTransaction;
import com.xsdq.polaris.domain.inventory.model.defect.Defect;
import com.xsdq.polaris.infrastructure.mapper.InventoryMapper;

import org.springframework.stereotype.Repository;

import java.math.BigDecimal;

@Repository
public class DefectStoreImpl implements DefectStore {
    private final InventoryMapper db;

    public DefectStoreImpl(InventoryMapper db) {
        this.db = db;
    }

    @Override
    @ParticipatingWriteTransaction
    public Defect defect(long id) {
        return db.defect(id);
    }

    @Override
    public boolean defectChanged(StockCountSnapshotDTO b) {
        return db.defectChanged(b);
    }

    @Override
    public int defectStart(
            String code, Defect d, String source, String ref, String reason, long user) {
        return db.defectStart(code, d, source, ref, reason, user);
    }

    @Override
    public int defectUpdate(Defect d) {
        return db.defectUpdate(d);
    }

    @Override
    public int defectLog(
            long id, String action, BigDecimal qty, BigDecimal amount, String reason, long user) {
        return db.defectLog(id, action, qty, amount, reason, user);
    }
}
