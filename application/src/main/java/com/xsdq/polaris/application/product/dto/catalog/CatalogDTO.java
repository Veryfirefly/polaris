package com.xsdq.polaris.application.product.dto.catalog;

import com.xsdq.polaris.application.product.dto.product.ProductFamilyDTO;
import com.xsdq.polaris.application.product.dto.product.ProductItemDTO;

import java.util.List;

public record CatalogDTO(
        List<CatalogReferenceDTO> categories,
        List<CatalogReferenceDTO> brands,
        List<ProductFamilyDTO> families,
        List<ProductItemDTO> items) {}
