package com.xsdq.polaris.application.product.dto.product;

import java.util.List;
import java.util.Map;

public record SpecificationDetailDTO(Long id, String model, Map<String, List<String>> values) {}
