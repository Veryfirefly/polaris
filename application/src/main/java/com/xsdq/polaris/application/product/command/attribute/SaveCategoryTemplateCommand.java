package com.xsdq.polaris.application.product.command.attribute;

import com.xsdq.polaris.application.product.dto.attribute.CategoryTemplateDTO.Rule;

import java.util.List;

public record SaveCategoryTemplateCommand(long categoryId, List<Rule> fields, int version) {}
