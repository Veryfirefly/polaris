package com.xsdq.polaris.application.inventory.contract.adjustment;

import com.xsdq.polaris.domain.inventory.model.batch.BatchId;

import java.math.BigDecimal;

public record StockCostAdjustment(BatchId batchId, BigDecimal amount, String code, String reason) {}
