package com.xsdq.polaris.infrastructure.query;

import com.xsdq.polaris.application.inventory.port.InventoryQueryReader;
import com.xsdq.polaris.infrastructure.mapper.InventoryMapper;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class InventoryQueryReaderImpl implements InventoryQueryReader {
    private final InventoryMapper db;

    public InventoryQueryReaderImpl(InventoryMapper db) {
        this.db = db;
    }

    @Override
    public List<Map<String, Object>> levels() {
        return db.levels();
    }

    @Override
    public List<Map<String, Object>> batches(boolean costs) {
        return db.batches(costs);
    }

    @Override
    public List<Map<String, Object>> rolls() {
        return db.rolls();
    }

    @Override
    public List<Map<String, Object>> flows(boolean costs) {
        return db.flows(costs);
    }

    @Override
    public List<Map<String, Object>> reservations() {
        return db.reservations();
    }

    @Override
    public List<Map<String, Object>> allocations() {
        return db.allocations();
    }

    @Override
    public List<Map<String, Object>> notices(long user) {
        return db.notices(user);
    }

    @Override
    public List<Map<String, Object>> counts() {
        return db.counts();
    }

    @Override
    public List<Map<String, Object>> defects(boolean costs) {
        return db.defects(costs);
    }

    @Override
    public List<Map<String, Object>> defectSummary(boolean costs) {
        return db.defectSummary(costs);
    }

    @Override
    public List<Map<String, Object>> losses(boolean costs) {
        return db.losses(costs);
    }
}
