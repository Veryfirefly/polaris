package com.xsdq.polaris.application.product.assembler;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;

import com.xsdq.polaris.application.product.dto.product.ProductFamilyDTO;
import com.xsdq.polaris.application.product.dto.product.ProductItemDTO;
import com.xsdq.polaris.application.product.dto.product.ProductProfileDTO;
import com.xsdq.polaris.application.product.dto.product.SpecificationDetailDTO;
import com.xsdq.polaris.domain.product.model.product.Product;
import com.xsdq.polaris.domain.product.model.product.ProductProfile;

public final class ProductAssembler {
    private ProductAssembler() {}

    public static Product toDomain(ProductFamilyDTO family) {
        return Product.create(
                family.name(),
                family.categoryId(),
                family.brandId(),
                Product.Kind.valueOf(text(family.kind(), 12)),
                policy(family.strategy()));
    }

    public static Product.Variant toVariant(
            ProductItemDTO input, Product.SpuId parent, String spec) {
        require(input.units() != null, "请填写单位");
        var units =
                input.units().stream()
                        .map(u -> new Product.Unit(u.name(), u.factor(), u.price(), u.barcodes()))
                        .toList();
        return new Product.Variant(
                parent,
                spec,
                policy(input.strategy()),
                input.fractional(),
                input.trackMaterial(),
                input.threshold(),
                input.warrantyMonths(),
                input.certificate(),
                input.enabled(),
                units);
    }

    private static Product.Strategy policy(String value) {
        return value == null || value.isBlank() ? null : Product.Strategy.valueOf(value);
    }

    public static ProductProfile toDomain(ProductProfileDTO input) {
        require(input.fields() != null && input.details() != null, "缺少规格配置");
        return new ProductProfile(
                input.model(),
                input.fields().stream()
                        .map(
                                f ->
                                        new ProductProfile.Field(
                                                f.key(),
                                                f.variant(),
                                                f.custom() == null
                                                        ? null
                                                        : ProductAttributeAssembler.toDomain(
                                                                f.custom())))
                        .toList(),
                input.common(),
                input.details().stream()
                        .map(d -> new ProductProfile.Detail(d.id(), d.model(), d.values()))
                        .toList());
    }

    public static ProductProfileDTO toProfileDTO(ProductProfile profile) {
        return new ProductProfileDTO(
                profile.model(),
                profile.fields().stream()
                        .map(
                                f ->
                                        new ProductProfileDTO.Field(
                                                f.key(),
                                                f.variant(),
                                                f.custom() == null
                                                        ? null
                                                        : ProductAttributeAssembler.toDTO(
                                                                f.custom(), 0)))
                        .toList(),
                profile.common(),
                profile.details().stream()
                        .map(d -> new SpecificationDetailDTO(d.id(), d.model(), d.values()))
                        .toList());
    }
}
