package com.xsdq.polaris.application.product.dto.product;

import com.xsdq.polaris.application.product.dto.attribute.AttributeDefinitionDTO;

import java.util.List;
import java.util.Map;

public record ProductProfileDTO(
        String model,
        List<Field> fields,
        Map<String, List<String>> common,
        List<SpecificationDetailDTO> details) {
    public record Field(String key, boolean variant, AttributeDefinitionDTO custom) {}
}
