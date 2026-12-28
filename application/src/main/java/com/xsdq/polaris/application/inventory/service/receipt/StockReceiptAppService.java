package com.xsdq.polaris.application.inventory.service.receipt;

import com.xsdq.polaris.application.inventory.assembler.InventoryAssembler;
import com.xsdq.polaris.application.inventory.contract.receipt.InventoryReceipt;
import com.xsdq.polaris.application.inventory.contract.receipt.StockReceiptRequest;
import com.xsdq.polaris.application.inventory.contract.receipt.StockReceiptResult;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.transaction.ParticipatingWriteTransaction;
import com.xsdq.polaris.domain.inventory.model.batch.Batch;
import com.xsdq.polaris.domain.inventory.model.batch.BatchId;
import com.xsdq.polaris.domain.inventory.policy.MaterialReceiptPolicy;
import com.xsdq.polaris.domain.inventory.repository.StockRepository;

public class StockReceiptAppService implements InventoryReceipt {
    private final StockRepository stock;
    private final OperatorContext user;

    public StockReceiptAppService(StockRepository stock, OperatorContext user) {
        this.stock = stock;
        this.user = user;
    }

    /** 采购已按 SKU 排序加锁，使用同一事务取得的规格快照。 */
    @Override
    @ParticipatingWriteTransaction
    public StockReceiptResult receive(StockReceiptRequest request) {
        var policy = InventoryAssembler.toPolicy(request.sku());
        var quantity = policy.quantity(request.quantity());
        var source =
                new StockRepository.Source(
                        "PURCHASE",
                        request.receiptLineId().value(),
                        request.supplierId().value(),
                        request.channelId().value(),
                        null,
                        false);
        var batch = Batch.create(policy.sku(), quantity, request.totalCost());
        var id =
                stock.receive(
                        batch,
                        source,
                        MaterialReceiptPolicy.validate(policy, quantity, request.materialLengths()),
                        new StockRepository.Event(
                                "RECEIPT", request.referenceNo(), user.currentId().value(), null));
        return new StockReceiptResult(new BatchId(id), quantity);
    }
}
