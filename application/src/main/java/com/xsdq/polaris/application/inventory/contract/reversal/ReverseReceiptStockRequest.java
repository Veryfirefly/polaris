package com.xsdq.polaris.application.inventory.contract.reversal;

import com.xsdq.polaris.domain.inventory.model.batch.BatchId;
import com.xsdq.polaris.domain.inventory.model.stock.StockFlowId;
import com.xsdq.polaris.domain.procurement.model.order.OrderLineId;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.util.List;

public record ReverseReceiptStockRequest(
        String code, String referenceNo, String reason, List<Line> lines) {
    public record Line(SkuId skuId, BatchId batchId, StockFlowId flowId, OrderLineId orderLineId) {}
}
