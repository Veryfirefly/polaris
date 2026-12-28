package com.xsdq.polaris.application.inventory.contract.receipt;

import com.xsdq.polaris.domain.inventory.model.batch.BatchId;

import java.math.BigDecimal;

public record StockReceiptResult(BatchId batchId, BigDecimal quantity) {}
