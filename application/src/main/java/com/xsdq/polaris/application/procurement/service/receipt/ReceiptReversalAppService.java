package com.xsdq.polaris.application.procurement.service.receipt;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.inventory.contract.reversal.InventoryReversal;
import com.xsdq.polaris.application.inventory.contract.reversal.ReverseReceiptStockRequest;
import com.xsdq.polaris.application.procurement.command.receipt.ReverseReceiptCommand;
import com.xsdq.polaris.application.procurement.port.PurchaseStorePort;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.domain.inventory.model.batch.BatchId;
import com.xsdq.polaris.domain.inventory.model.stock.StockFlowId;
import com.xsdq.polaris.domain.procurement.model.order.OrderLineId;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.util.Map;

public class ReceiptReversalAppService {
    private final PurchaseStorePort purchases;
    private final InventoryReversal inventory;

    public ReceiptReversalAppService(PurchaseStorePort purchases, InventoryReversal inventory) {
        this.purchases = purchases;
        this.inventory = inventory;
    }

    /** 入库批次、材料、订单进度及费用必须整单回退，否则采购剩余量会与实物分离。 */
    @WriteTransaction
    public void reverse(long receiptId, ReverseReceiptCommand input) {
        var lines = purchases.received(receiptId);
        require(!lines.isEmpty(), "入库单不存在");
        var first = lines.getFirst();
        var order = first.orderId() == null ? null : purchases.load(first.orderId());
        var code = text(input.code(), 64);
        var note = text(input.reason(), 255);
        var batches =
                lines.stream()
                        .map(
                                line ->
                                        new ReverseReceiptStockRequest.Line(
                                                new SkuId(line.skuId()),
                                                new BatchId(line.batchId()),
                                                new StockFlowId(line.flowId()),
                                                line.orderLineId() == null
                                                        ? null
                                                        : new OrderLineId(line.orderLineId())))
                        .toList();
        inventory.reverseReceipt(new ReverseReceiptStockRequest(code, first.code(), note, batches));
        if (order != null) {
            for (var line : lines) {
                purchases.restoreLine(line.orderLineId(), line.qty());
                order = order.reverseReceipt(line.subtotal(), line.orderFee());
            }
            purchases.progress(first.orderId(), order, null);
        }
        AuditFacts.change(
                receiptId, Map.of("state", "RECEIVED"), Map.of("state", "REVERSED", "code", code));
    }
}
