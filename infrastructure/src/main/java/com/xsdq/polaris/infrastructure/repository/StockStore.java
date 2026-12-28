package com.xsdq.polaris.infrastructure.repository;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import com.xsdq.polaris.application.inventory.assembler.InventoryAssembler;
import com.xsdq.polaris.application.product.contract.sku.SkuTradingPolicy;
import com.xsdq.polaris.application.transaction.ParticipatingWriteTransaction;
import com.xsdq.polaris.domain.inventory.model.batch.Batch;
import com.xsdq.polaris.domain.inventory.model.batch.BatchId;
import com.xsdq.polaris.domain.inventory.model.stock.StockPolicy;
import com.xsdq.polaris.domain.inventory.policy.StockPlan;
import com.xsdq.polaris.domain.inventory.repository.StockRepository;
import com.xsdq.polaris.domain.product.model.product.SkuId;
import com.xsdq.polaris.infrastructure.mapper.CatalogMapper.Key;
import com.xsdq.polaris.infrastructure.mapper.InventoryMapper;
import com.xsdq.polaris.infrastructure.mapper.StockMapper;
import com.xsdq.polaris.infrastructure.persistence.StockRow;

import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.*;

@Repository
public class StockStore implements StockRepository {
    private final StockMapper db;
    private final InventoryMapper inventory;
    private final SkuTradingPolicy skus;

    public StockStore(StockMapper db, InventoryMapper inventory, SkuTradingPolicy skus) {
        this.db = db;
        this.inventory = inventory;
        this.skus = skus;
    }

    @ParticipatingWriteTransaction
    public StockPolicy lockSku(SkuId id) {
        return InventoryAssembler.toPolicy(skus.lockSku(id));
    }

    public List<Batch> batches(SkuId id) {
        return db.batches(id.value()).stream().map(StockRow::toBatch).toList();
    }

    public List<Material> materials(SkuId id) {
        return db.materials(id.value());
    }

    public Batch get(BatchId id) {
        var row = db.batch(id.value());
        require(row != null, "库存批次不存在");
        return row.toBatch();
    }

    public void update(Material material) {
        db.material(material);
    }

    private String number(String prefix) {
        return prefix
                + "-"
                + UUID.randomUUID()
                        .toString()
                        .replace("-", "")
                        .substring(0, 16)
                        .toUpperCase(Locale.ROOT);
    }

    public long receive(Batch b, Source s, List<BigDecimal> lengths, Event e) {
        var key = new Key();
        db.receive(b, s, number("B"), key);
        for (var qty : lengths) db.roll(key.id, number("RL"), qty);
        db.flow(key.id, null, b.qty(), b.cost(), b.qty(), e);
        return key.id;
    }

    public void post(Batch.Movement m, Long material, Event e) {
        if (m.quantity().signum() < 0) {
            var sku = m.next().sku();
            require(
                    StockPlan.available(batches(sku), inventory.floating(sku.value()))
                                    .add(m.quantity())
                                    .signum()
                            >= 0,
                    "库存已预占，不能直接扣减");
        }
        db.change(m.next());
        db.flow(m.next().id().value(), material, m.quantity(), m.amount(), m.next().qty(), e);
    }

    public void reserve(Batch batch) {
        db.change(batch);
    }
}
