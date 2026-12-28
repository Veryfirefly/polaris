package com.xsdq.polaris.application.product.service.profile;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.product.assembler.ProductAssembler;
import com.xsdq.polaris.application.product.command.product.SaveProductCommand;
import com.xsdq.polaris.application.product.dto.product.SpecificationImpactDTO;
import com.xsdq.polaris.application.product.port.SkuUsageReader;
import com.xsdq.polaris.application.product.service.access.CatalogAccess;
import com.xsdq.polaris.application.product.service.attribute.AttributeLibrary;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.domain.product.model.product.Product.SpuId;
import com.xsdq.polaris.domain.product.model.product.ProductProfile;
import com.xsdq.polaris.domain.product.repository.CatalogRepository;
import com.xsdq.polaris.domain.product.repository.ProfileRepository;

import java.util.ArrayList;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public class ProductAppService {
    private final CatalogRepository catalog;
    private final ProfileRepository profiles;
    private final SkuUsageReader constraints;
    private final AttributeLibrary library;
    private final CatalogAccess permissions;
    private final CatalogWriter writer;

    public ProductAppService(
            CatalogRepository catalog,
            ProfileRepository profiles,
            SkuUsageReader constraints,
            AttributeLibrary library,
            CatalogAccess permissions,
            CatalogWriter writer) {
        this.catalog = catalog;
        this.profiles = profiles;
        this.constraints = constraints;
        this.library = library;
        this.permissions = permissions;
        this.writer = writer;
    }

    @WriteTransaction
    public long save(SaveProductCommand input) {
        require(
                input.family() != null && input.items() != null && input.profile() != null,
                "请完整提交商品与规格");
        profiles.lockCatalog();
        var family = input.family();
        var key = family.id() == null ? null : new SpuId(family.id());
        var previous = key == null ? null : catalog.lock(key);
        var old = key == null ? null : profiles.profile(key);
        var definitions = library.definitions();
        var next = ProductAssembler.toDomain(input.profile()).checked(definitions, old);
        require(next.details().size() == input.items().size(), "规格数据不一致");
        permissions.family(family, previous, next, old);
        if (old != null && !old.axes().equals(next.axes())) require(input.confirmed(), "请确认规格调整影响");
        var variants = key == null ? Map.<Long, CatalogRepository.Item>of() : variants(key);
        var usage =
                key == null
                        ? Set.<Long>of()
                        : constraints.usage(family.id()).stream()
                                .filter(SpecificationImpactDTO::used)
                                .map(SpecificationImpactDTO::skuId)
                                .collect(Collectors.toSet());
        var priorDetails = old == null ? Map.<Long, ProductProfile.Detail>of() : old.existing();
        for (int i = 0; i < input.items().size(); i++) {
            var item = input.items().get(i);
            var row = next.details().get(i);
            require(item != null && Objects.equals(item.id(), row.id()), "SKU 与规格不匹配");
            var prior = item.id() == null ? null : variants.get(item.id());
            require(item.id() == null || prior != null, "无效的 SKU");
            permissions.item(
                    item, prior, prior == null || !priorDetails.get(item.id()).equals(row));
            if (prior != null && usage.contains(item.id()))
                require(!next.requiresCorrection(old, item.id()), "已有业务记录，请通过规格纠错修改");
        }
        var id = new SpuId(writer.saveFamily(family, previous));
        var parent = catalog.lock(id);
        var details = new ArrayList<ProductProfile.Detail>();
        for (int i = 0; i < input.items().size(); i++) {
            var item = input.items().get(i);
            var row = next.details().get(i);
            var prior = item.id() == null ? null : variants.get(item.id());
            long sku = writer.saveSku(item, parent, prior, next.caption(row, definitions));
            details.add(row.bind(sku));
        }
        var result = new ProductProfile(next.model(), next.fields(), next.common(), details);
        profiles.save(id, result);
        AuditFacts.change(id.value(), old == null ? Map.of() : facts(old), facts(result));
        return id.value();
    }

    private Map<Long, CatalogRepository.Item> variants(SpuId id) {
        return catalog.variants(id).stream()
                .collect(Collectors.toMap(i -> i.id().value(), Function.identity()));
    }

    private Map<String, Object> facts(ProductProfile p) {
        return Map.of(
                "model",
                p.model(),
                "fields",
                p.fields(),
                "parameters",
                p.common(),
                "specifications",
                p.details());
    }
}
