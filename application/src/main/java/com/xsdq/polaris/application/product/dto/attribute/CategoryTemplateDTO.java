package com.xsdq.polaris.application.product.dto.attribute;

import java.util.List;

public record CategoryTemplateDTO(long categoryId, List<Rule> fields, int version) {
    public record Rule(String key, Boolean variant, boolean hidden, boolean inherited) {}
}
