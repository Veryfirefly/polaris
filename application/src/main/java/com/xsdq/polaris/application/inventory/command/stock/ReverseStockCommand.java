package com.xsdq.polaris.application.inventory.command.stock;

public record ReverseStockCommand(String code, long skuId, String reason, Long flowId) {}
