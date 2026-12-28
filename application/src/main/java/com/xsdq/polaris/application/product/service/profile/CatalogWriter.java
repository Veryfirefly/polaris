package com.xsdq.polaris.application.product.service.profile;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.product.assembler.ProductAssembler;
import com.xsdq.polaris.application.product.dto.product.ProductFamilyDTO;
import com.xsdq.polaris.application.product.dto.product.ProductItemDTO;
import com.xsdq.polaris.application.product.port.SkuUsageReader;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.transaction.ParticipatingWriteTransaction;
import com.xsdq.polaris.domain.product.model.product.Product;
import com.xsdq.polaris.domain.product.model.product.Product.SpuId;
import com.xsdq.polaris.domain.product.model.product.Product.Variant;
import com.xsdq.polaris.domain.product.model.product.SkuId;
import com.xsdq.polaris.domain.product.policy.ProductStrategyPolicy;
import com.xsdq.polaris.domain.product.repository.CatalogRepository;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class CatalogWriter {
    private final CatalogRepository repository;
    private final SkuUsageReader constraints;
    private final OperatorContext operator;

    public CatalogWriter(
            CatalogRepository repository, SkuUsageReader constraints, OperatorContext operator) {
        this.repository = repository;
        this.constraints = constraints;
        this.operator = operator;
    }

    @ParticipatingWriteTransaction
    public long saveFamily(ProductFamilyDTO family, CatalogRepository.Family old) {
        var product = ProductAssembler.toDomain(family);
        require(repository.validReference(false, family.categoryId()), "分类不可用");
        require(
                family.brandId() == null || repository.validReference(true, family.brandId()),
                "品牌不可用");
        var key = family.id() == null ? null : new SpuId(family.id());

        if (old != null && old.product().changesDefaultStrategy(product)) {
            var impacts =
                    repository.variants(key).stream()
                            .filter(item -> item.variant().inheritsStrategy())
                            .map(
                                    item ->
                                            new ProductStrategyPolicy.Impact(
                                                    item.code(),
                                                    item.variant(),
                                                    constraints.blockingStock(item.id())))
                            .toList();
            ProductStrategyPolicy.checkDefaultChange(product.strategy(), impacts);
        }
        long id = repository.save(new CatalogRepository.Family(key, product, family.version()));
        AuditFacts.change(id, old == null ? Map.of() : facts(old.product()), facts(product));
        return id;
    }

    private Map<String, Object> facts(Product p) {
        return Map.of(
                "name",
                p.name(),
                "strategy",
                String.valueOf(p.strategy()),
                "categoryId",
                p.categoryId(),
                "brandId",
                String.valueOf(p.brandId()));
    }

    @ParticipatingWriteTransaction
    public long saveSku(
            ProductItemDTO input,
            CatalogRepository.Family parent,
            CatalogRepository.Item old,
            String spec) {
        var variant = ProductAssembler.toVariant(input, parent.id(), spec);
        parent.product().checkVariant(variant);
        if (old != null && old.variant().requiresEmptyStock(variant, parent.product().strategy())) {
            ProductStrategyPolicy.checkVariantChange(
                    constraints.blockingStock(new SkuId(input.id())));
        }
        String code =
                old == null
                        ? "SKU-"
                                + UUID.randomUUID()
                                        .toString()
                                        .replace("-", "")
                                        .substring(0, 14)
                                        .toUpperCase(Locale.ROOT)
                        : old.code();
        var item =
                new CatalogRepository.Item(
                        old == null ? null : old.id(), code, variant, input.version());
        long id = repository.save(item, operator.currentId().value());
        AuditFacts.change(id, old == null ? Map.of() : facts(old.variant()), facts(variant));
        return id;
    }

    private Map<String, Object> facts(Variant v) {
        return Map.of(
                "spec",
                v.spec(),
                "strategy",
                String.valueOf(v.strategy()),
                "enabled",
                v.enabled(),
                "price",
                v.units().getFirst().price(),
                "trackMaterial",
                v.trackMaterial(),
                "warrantyMonths",
                v.warrantyMonths());
    }
}
