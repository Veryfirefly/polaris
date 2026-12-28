package com.xsdq.polaris.application.product.command.attribute;

import com.xsdq.polaris.application.product.dto.attribute.AttributeDefinitionDTO.Option;

import java.math.BigDecimal;
import java.util.List;

public record SaveAttributeCommand(
        String key,
        String name,
        String type,
        String unit,
        int digits,
        BigDecimal min,
        BigDecimal max,
        List<Option> options,
        boolean enabled,
        int version) {}
