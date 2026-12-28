package com.xsdq.polaris.application.product.contract.sku;

import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.math.BigDecimal;

public record SkuSnapshot(
        SkuId sku,
        String strategy,
        boolean fractional,
        boolean material,
        BigDecimal threshold,
        boolean enabled,
        String base) {}
