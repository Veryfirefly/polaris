package com.xsdq.polaris.application.product.command.product;

import com.xsdq.polaris.application.product.dto.product.SpecificationDetailDTO;
import com.xsdq.polaris.application.product.dto.product.SpecificationImpactDTO;

public record CorrectSpecificationCommand(
        long spuId,
        int version,
        long skuId,
        SpecificationDetailDTO detail,
        SpecificationImpactDTO impact,
        String reason) {}
