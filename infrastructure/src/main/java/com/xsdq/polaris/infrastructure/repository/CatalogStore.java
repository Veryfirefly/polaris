package com.xsdq.polaris.infrastructure.repository;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.domain.product.model.product.Product.*;

import com.xsdq.polaris.domain.product.model.product.Product;
import com.xsdq.polaris.domain.product.repository.CatalogRepository;
import com.xsdq.polaris.infrastructure.mapper.CatalogMapper;
import com.xsdq.polaris.infrastructure.mapper.CatalogMapper.*;
import com.xsdq.polaris.infrastructure.persistence.assembler.CatalogItemAssembler;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.*;

import java.util.*;

@Repository
public class CatalogStore implements CatalogRepository {
    private final CatalogMapper db;

    public CatalogStore(CatalogMapper db) {
        this.db = db;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Family lock(SpuId id) {
        var f = db.lock(id.value());
        require(f != null, "商品款式不存在");
        return new Family(
                id,
                new Product(
                        f.name(),
                        f.categoryId(),
                        f.brandId(),
                        Kind.valueOf(f.kind()),
                        strategy(f.strategy())),
                f.version());
    }

    private Strategy strategy(String strategy) {
        return strategy == null ? null : Strategy.valueOf(strategy);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public List<Item> variants(SpuId id) {
        long spuId = id.value();
        return CatalogItemAssembler.toDomain(id, db.codes(spuId), db.units(spuId), db.items(spuId));
    }

    public boolean validReference(boolean brand, long id) {
        return db.references(brand, false).stream().anyMatch(r -> r.id() == id && r.enabled());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public long saveReference(Reference r) {
        var key = new Key();
        if (r.id() == null) {
            db.addReference(r, key);
            return key.id;
        }
        var parents = new HashMap<Long, Long>();
        db.references(r.brand(), true).forEach(v -> parents.put(v.id(), v.parentId()));
        var seen = new HashSet<Long>();
        seen.add(r.id());
        for (Long p = r.parentId(); p != null; p = parents.get(p)) require(seen.add(p), "分类不能循环引用");
        require(db.changeReference(r) == 1, "资料不存在");
        return r.id();
    }

    public long save(Family f) {
        var key = new Key();
        if (f.id() == null) db.addFamily(f, key);
        else require(db.editFamily(f) == 1, "款式已更新，请刷新重试");
        return f.id() == null ? key.id : f.id().value();
    }

    public long save(Item item, long operator) {
        var key = new Key();
        if (item.id() == null) db.addItem(item, key);
        else require(db.editItem(item) == 1, "规格已更新，请刷新重试");
        long id = item.id() == null ? key.id : item.id().value();
        var units = item.variant().units();
        var existing = new HashMap<String, Pack>();
        long spu = item.variant().spuId().value();
        db.units(spu).stream().filter(u -> u.skuId() == id).forEach(u -> existing.put(u.name(), u));
        var retained = new HashSet<String>();
        var oldCodes = db.codes(spu);
        for (var old : existing.values()) {
            var replacement = units.stream().filter(u -> u.name().equals(old.name())).findFirst();
            for (var b : oldCodes) {
                if (b.unitId() != old.id()) continue;
                if (replacement.isPresent() && replacement.get().barcodes().contains(b.code()))
                    retained.add(b.code());
                else db.archiveCode(b.id(), operator);
            }
            if (replacement.isEmpty()) db.archiveUnit(old.id(), operator);
        }
        for (var u : units) {
            var prev = existing.get(u.name());
            var pack =
                    new Pack(
                            prev == null ? 0 : prev.id(),
                            id,
                            u.name(),
                            u.factor(),
                            u.price(),
                            u == units.getFirst());
            long unitId;
            if (prev == null) {
                var uk = new Key();
                db.addUnit(pack, uk);
                unitId = uk.id;
            } else {
                db.editUnit(pack);
                unitId = prev.id();
            }
            for (String code : u.barcodes()) if (!retained.contains(code)) db.addCode(unitId, code);
        }
        return id;
    }
}
