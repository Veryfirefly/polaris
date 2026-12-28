package com.xsdq.polaris.application.product.service.correction;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.product.command.product.CorrectSpecificationCommand;
import com.xsdq.polaris.application.product.port.SkuUsageReader;
import com.xsdq.polaris.application.product.service.access.CatalogAccess;
import com.xsdq.polaris.application.product.service.attribute.AttributeLibrary;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.domain.product.model.product.Product.SpuId;
import com.xsdq.polaris.domain.product.model.product.ProductProfile;
import com.xsdq.polaris.domain.product.repository.CatalogRepository;
import com.xsdq.polaris.domain.product.repository.ProfileRepository;

import java.util.Map;

public class SpecificationCorrectionAppService {
    private final CatalogRepository catalog;
    private final ProfileRepository profiles;
    private final SkuUsageReader constraints;
    private final AttributeLibrary library;
    private final CatalogAccess permissions;
    private final OperatorContext operator;

    public SpecificationCorrectionAppService(
            CatalogRepository catalog,
            ProfileRepository profiles,
            SkuUsageReader constraints,
            AttributeLibrary library,
            CatalogAccess permissions,
            OperatorContext operator) {
        this.catalog = catalog;
        this.profiles = profiles;
        this.constraints = constraints;
        this.library = library;
        this.permissions = permissions;
        this.operator = operator;
    }

    @WriteTransaction
    public long correct(CorrectSpecificationCommand input) {
        permissions.check("correct");
        var reason = text(input.reason(), 255);
        profiles.lockCatalog();
        var key = new SpuId(input.spuId());
        var parent = catalog.lock(key);
        require(parent.version() == input.version(), "商品已变更，请刷新");
        var item =
                catalog.variants(key).stream()
                        .filter(row -> row.id().value() == input.skuId())
                        .findFirst()
                        .orElse(null);
        require(item != null && input.detail() != null, "规格不存在");
        var usage =
                constraints.usage(input.spuId()).stream()
                        .filter(u -> u.skuId() == input.skuId())
                        .findFirst()
                        .orElseThrow();
        require(usage.used() && usage.equals(input.impact()), "请重新核对业务影响");
        var before = profiles.profile(key);
        var changed =
                new ProductProfile.Detail(
                        input.skuId(), input.detail().model(), input.detail().values());
        var definitions = library.definitions();
        var after = before.correctSpecification(changed, definitions);
        var detail = after.existing().get(input.skuId());
        var variant = item.variant().relabel(after.caption(detail, definitions));
        catalog.save(parent);
        catalog.save(
                new CatalogRepository.Item(item.id(), item.code(), variant, item.version()),
                operator.currentId().value());
        profiles.save(key, after);
        profiles.correct(item.id(), before, after, reason, operator.currentId().value());
        AuditFacts.change(
                input.skuId(),
                Map.of("detail", before.existing().get(input.skuId())),
                Map.of("detail", detail, "reason", reason));
        return input.skuId();
    }
}
