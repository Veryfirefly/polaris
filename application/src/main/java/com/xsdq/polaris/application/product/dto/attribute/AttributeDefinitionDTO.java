package com.xsdq.polaris.application.product.dto.attribute;

import java.math.BigDecimal;
import java.util.List;

public record AttributeDefinitionDTO(
        String key,
        String name,
        String type,
        String unit,
        int digits,
        BigDecimal min,
        BigDecimal max,
        List<Option> options,
        boolean enabled,
        int version) {
    public record Option(String id, String label, boolean enabled) {}
}
