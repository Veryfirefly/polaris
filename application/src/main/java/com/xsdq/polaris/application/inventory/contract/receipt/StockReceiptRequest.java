package com.xsdq.polaris.application.inventory.contract.receipt;

import com.xsdq.polaris.application.product.contract.sku.SkuSnapshot;
import com.xsdq.polaris.domain.procurement.model.order.ChannelId;
import com.xsdq.polaris.domain.procurement.model.order.SupplierId;
import com.xsdq.polaris.domain.procurement.model.receipt.ReceiptLineId;

import java.math.BigDecimal;
import java.util.List;

public record StockReceiptRequest(
        SkuSnapshot sku,
        ReceiptLineId receiptLineId,
        SupplierId supplierId,
        ChannelId channelId,
        BigDecimal quantity,
        BigDecimal totalCost,
        List<BigDecimal> materialLengths,
        String referenceNo) {}
