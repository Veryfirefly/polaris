package com.xsdq.polaris.application.product.command.catalog;

public record SaveCategoryCommand(Long id, String name, Long parentId, boolean enabled) {}
