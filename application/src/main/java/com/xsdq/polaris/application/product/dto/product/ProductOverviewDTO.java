package com.xsdq.polaris.application.product.dto.product;

import com.xsdq.polaris.application.product.dto.attribute.AttributeDefinitionDTO;
import com.xsdq.polaris.application.product.dto.attribute.CategoryTemplateDTO;
import com.xsdq.polaris.application.product.dto.catalog.CatalogReferenceDTO;

import java.util.List;
import java.util.Map;

public record ProductOverviewDTO(
        List<CatalogReferenceDTO> categories,
        List<CatalogReferenceDTO> brands,
        List<ProductFamilyDTO> families,
        List<ProductItemDTO> items,
        List<AttributeDefinitionDTO> attributes,
        List<CategoryTemplateDTO> templates,
        Map<Long, ProductProfileDTO> profiles,
        List<SpecificationImpactDTO> usage) {}
