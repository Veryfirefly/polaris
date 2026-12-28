package com.xsdq.polaris.application.inventory.command.count;

public record StartStockCountCommand(
        String code, Long categoryId, Long skuId, Long batchId, boolean defective) {}
