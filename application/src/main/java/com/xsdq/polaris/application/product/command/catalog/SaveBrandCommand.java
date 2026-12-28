package com.xsdq.polaris.application.product.command.catalog;

public record SaveBrandCommand(Long id, String name, Long parentId, boolean enabled) {}
