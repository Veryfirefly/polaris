package com.xsdq.polaris.infrastructure.repository.inventory;

import com.xsdq.polaris.application.inventory.port.InventoryNoticeWriter;
import com.xsdq.polaris.infrastructure.mapper.InventoryMapper;

import org.springframework.stereotype.Repository;

@Repository
public class InventoryNoticeWriterImpl implements InventoryNoticeWriter {
    private final InventoryMapper db;

    public InventoryNoticeWriterImpl(InventoryMapper db) {
        this.db = db;
    }

    @Override
    public int notice(String ref, long user, String message) {
        return db.notice(ref, user, message);
    }
}
