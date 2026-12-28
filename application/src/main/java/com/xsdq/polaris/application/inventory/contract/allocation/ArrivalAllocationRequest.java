package com.xsdq.polaris.application.inventory.contract.allocation;

import com.xsdq.polaris.domain.inventory.model.batch.BatchId;
import com.xsdq.polaris.domain.procurement.model.order.OrderLineId;

import java.math.BigDecimal;
import java.util.Map;

public record ArrivalAllocationRequest(
        OrderLineId orderLineId,
        BatchId batchId,
        BigDecimal actualQuantity,
        boolean lastReceipt,
        Map<Long, BigDecimal> allocations,
        String reason) {}
