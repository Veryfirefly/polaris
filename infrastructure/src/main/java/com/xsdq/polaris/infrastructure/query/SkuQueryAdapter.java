package com.xsdq.polaris.infrastructure.query;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import com.xsdq.polaris.application.product.contract.sku.SkuLookup;
import com.xsdq.polaris.application.product.contract.sku.SkuSnapshot;
import com.xsdq.polaris.application.product.contract.sku.SkuTradingPolicy;
import com.xsdq.polaris.application.transaction.ParticipatingWriteTransaction;
import com.xsdq.polaris.domain.product.model.product.SkuId;
import com.xsdq.polaris.infrastructure.mapper.CatalogMapper;
import com.xsdq.polaris.infrastructure.mapper.StockMapper;

import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
public class SkuQueryAdapter implements SkuLookup, SkuTradingPolicy {
    private final CatalogMapper catalog;
    private final StockMapper stock;

    public SkuQueryAdapter(CatalogMapper catalog, StockMapper stock) {
        this.catalog = catalog;
        this.stock = stock;
    }

    @Override
    public Map<String, SkuId> findByCodes(Set<String> codes) {
        if (codes.isEmpty()) return Map.of();
        return catalog.skuCodes(codes).stream()
                .collect(Collectors.toMap(CatalogMapper.SkuCode::code, row -> new SkuId(row.id())));
    }

    @Override
    @ParticipatingWriteTransaction
    public SkuSnapshot lockSku(SkuId id) {
        var row = stock.lock(id.value());
        require(row != null, "请选择实物商品");
        return new SkuSnapshot(
                id,
                row.strategy(),
                row.fractional(),
                row.material(),
                row.threshold(),
                row.enabled(),
                row.base());
    }

    @Override
    public BigDecimal factor(SkuId id, String unit) {
        return stock.factor(id.value(), unit);
    }
}
