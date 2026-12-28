package com.xsdq.polaris.application.procurement.service.receipt;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.domain.procurement.policy.PurchaseAmountPolicy.money;

import static java.math.BigDecimal.ZERO;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.inventory.contract.allocation.ArrivalAllocationRequest;
import com.xsdq.polaris.application.inventory.contract.allocation.InventoryAllocation;
import com.xsdq.polaris.application.inventory.contract.receipt.InventoryReceipt;
import com.xsdq.polaris.application.inventory.contract.receipt.StockReceiptRequest;
import com.xsdq.polaris.application.procurement.assembler.PurchaseAssembler;
import com.xsdq.polaris.application.procurement.command.receipt.ReceivePurchaseCommand;
import com.xsdq.polaris.application.procurement.port.PurchaseStorePort;
import com.xsdq.polaris.application.procurement.service.preparation.PurchasePreparation;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.domain.procurement.model.order.OrderLineId;
import com.xsdq.polaris.domain.procurement.model.receipt.ReceiptLineId;

import java.math.BigDecimal;
import java.util.Map;

public class PurchaseReceiptAppService {
    private final PurchaseStorePort db;
    private final OperatorContext user;
    private final PurchasePreparation preparation;
    private final InventoryReceipt receipts;
    private final InventoryAllocation allocations;

    public PurchaseReceiptAppService(
            PurchaseStorePort db,
            OperatorContext user,
            PurchasePreparation preparation,
            InventoryReceipt receipts,
            InventoryAllocation allocations) {
        this.db = db;
        this.user = user;
        this.preparation = preparation;
        this.receipts = receipts;
        this.allocations = allocations;
    }

    /** 订单进度、入库明细、库存流水与到货预占必须一起提交。 */
    @WriteTransaction
    public long receive(ReceivePurchaseCommand cmd) {
        var prepared = preparation.prepareReceipt(cmd);
        var purchase = prepared.purchase();
        var order = prepared.sourceOrder();
        var lines = prepared.lines();
        BigDecimal share = ZERO;
        if (order != null) {
            var result =
                    order.receive(
                            purchase.amount(),
                            db.pending(cmd.orderId()).isEmpty(),
                            cmd.orderFee() == null ? null : money(cmd.orderFee()));
            db.progress(cmd.orderId(), result.order(), null);
            share = result.share();
        }
        var receipt = PurchaseAssembler.toReceipt(purchase, lines, cmd.lines(), share);
        long id = db.receipt(receipt, cmd.orderId(), user.currentId().value());
        for (int i = 0; i < lines.size(); i++) {
            var entry = receipt.entries().get(i);
            var detail = cmd.lines().get(i);
            var rule = prepared.rules().get(detail.skuId());
            require(detail.warrantyMonths() == null || detail.warrantyMonths() >= 0, "质保期限无效");
            var line = db.entry(id, entry, detail);
            var result =
                    receipts.receive(
                            new StockReceiptRequest(
                                    rule,
                                    new ReceiptLineId(line),
                                    purchase.supplier(),
                                    purchase.channel(),
                                    entry.actual(),
                                    entry.cost(),
                                    detail.lengths(),
                                    purchase.code()));
            if (detail.orderLineId() != null) {
                boolean last =
                        db.pending(cmd.orderId()).stream()
                                .noneMatch(p -> p.id() == detail.orderLineId());
                allocations.allocateArrival(
                        new ArrivalAllocationRequest(
                                new OrderLineId(detail.orderLineId()),
                                result.batchId(),
                                result.quantity(),
                                last,
                                detail.distribution(),
                                detail.distributionReason()));
            }
        }
        AuditFacts.change(id, Map.of(), Map.of("code", purchase.code(), "lines", lines.size()));
        return id;
    }
}
