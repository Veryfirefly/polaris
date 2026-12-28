package com.xsdq.polaris.application.product.dto.product;

public record ProductFamilyDTO(
        Long id,
        String name,
        long categoryId,
        Long brandId,
        String kind,
        String strategy,
        int version) {}
