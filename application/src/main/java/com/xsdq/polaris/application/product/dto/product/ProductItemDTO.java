package com.xsdq.polaris.application.product.dto.product;

import java.math.BigDecimal;
import java.util.List;

public record ProductItemDTO(
        Long id,
        long spuId,
        String code,
        String spec,
        String strategy,
        boolean fractional,
        boolean trackMaterial,
        BigDecimal threshold,
        int warrantyMonths,
        boolean certificate,
        boolean enabled,
        int version,
        List<Unit> units) {
    public record Unit(String name, BigDecimal factor, BigDecimal price, List<String> barcodes) {}
}
