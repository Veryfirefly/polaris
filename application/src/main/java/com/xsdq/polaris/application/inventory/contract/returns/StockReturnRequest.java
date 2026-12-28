package com.xsdq.polaris.application.inventory.contract.returns;

import com.xsdq.polaris.domain.inventory.model.batch.BatchId;
import com.xsdq.polaris.domain.inventory.model.stock.MaterialId;

import java.math.BigDecimal;

public record StockReturnRequest(
        BatchId batchId, MaterialId materialId, BigDecimal quantity, String code, String reason) {}
