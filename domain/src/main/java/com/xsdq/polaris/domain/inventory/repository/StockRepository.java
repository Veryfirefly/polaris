package com.xsdq.polaris.domain.inventory.repository;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import com.xsdq.polaris.domain.inventory.model.batch.Batch;
import com.xsdq.polaris.domain.inventory.model.batch.BatchId;
import com.xsdq.polaris.domain.inventory.model.stock.StockPolicy;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

public interface StockRepository {
    record Source(
            String kind,
            Long line,
            Long supplier,
            Long channel,
            LocalDate date,
            boolean estimated) {}

    record Event(String action, String reference, long operator, String reason) {}

    record Material(long id, long batch, BigDecimal qty, BigDecimal reserved) {
        public BigDecimal available() {
            return qty.subtract(reserved);
        }

        public Material change(BigDecimal removed, BigDecimal hold) {
            var rest = qty.subtract(removed);
            var next = reserved.add(hold);
            require(next.signum() >= 0 && rest.compareTo(next) >= 0, "剩余连续长度不能满足预占");
            return new Material(id, batch, rest, next);
        }
    }

    StockPolicy lockSku(SkuId id);

    List<Batch> batches(SkuId id);

    List<Material> materials(SkuId id);

    Batch get(BatchId id);

    void update(Material material);

    long receive(Batch batch, Source source, List<BigDecimal> lengths, Event event);

    void post(Batch.Movement movement, Long material, Event event);

    void reserve(Batch batch);
}
