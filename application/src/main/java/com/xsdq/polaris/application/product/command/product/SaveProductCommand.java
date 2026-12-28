package com.xsdq.polaris.application.product.command.product;

import com.xsdq.polaris.application.product.dto.product.ProductFamilyDTO;
import com.xsdq.polaris.application.product.dto.product.ProductItemDTO;
import com.xsdq.polaris.application.product.dto.product.ProductProfileDTO;

import java.util.List;

public record SaveProductCommand(
        ProductFamilyDTO family,
        List<ProductItemDTO> items,
        ProductProfileDTO profile,
        boolean confirmed) {}
