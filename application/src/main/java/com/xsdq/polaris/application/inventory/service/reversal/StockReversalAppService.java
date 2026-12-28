package com.xsdq.polaris.application.inventory.service.reversal;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;

import com.xsdq.polaris.application.inventory.contract.reversal.InventoryReversal;
import com.xsdq.polaris.application.inventory.contract.reversal.ReverseReceiptStockRequest;
import com.xsdq.polaris.application.inventory.port.StockOperationStore;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.transaction.ParticipatingWriteTransaction;
import com.xsdq.polaris.domain.inventory.repository.StockRepository;

import java.math.BigDecimal;

public class StockReversalAppService implements InventoryReversal {
    private final StockRepository stock;
    private final StockOperationStore operations;
    private final OperatorContext user;

    public StockReversalAppService(
            StockRepository stock, StockOperationStore operations, OperatorContext user) {
        this.stock = stock;
        this.operations = operations;
        this.user = user;
    }

    @Override
    @ParticipatingWriteTransaction
    public void reverseReceipt(ReverseReceiptStockRequest request) {
        var code = text(request.code(), 64);
        var reason = text(request.reason(), 255);
        var actor = user.currentId().value();
        operations.claim(code, "REVERSE_RECEIPT", request.referenceNo(), actor, reason);
        // 保持原入库明细的 SKU、批次升序，同一张单只认领一次冲销编号。
        for (var line : request.lines()) {
            var rule = stock.lockSku(line.skuId());
            var id = line.batchId();
            Long orderLine = line.orderLineId() == null ? null : line.orderLineId().value();
            require(
                    !operations.affected(id.value(), orderLine),
                    "批次 " + id.value() + " 已有后续业务或采购分配，请办理专项调整");
            var batch = stock.get(id);
            require(batch.originalQty().compareTo(batch.available()) == 0, "已占用或已领用，请办理专项调整");
            if (rule.material()) {
                for (var material : stock.materials(rule.sku())) {
                    if (material.batch() == id.value())
                        stock.update(material.change(material.qty(), BigDecimal.ZERO));
                }
            }
            operations.reverse(line.flowId().value(), code);
            stock.post(
                    batch.issue(batch.qty()),
                    null,
                    new StockRepository.Event("REVERSE", code, actor, reason));
        }
    }
}
