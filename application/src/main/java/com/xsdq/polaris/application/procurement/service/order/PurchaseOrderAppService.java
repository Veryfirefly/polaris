package com.xsdq.polaris.application.procurement.service.order;

import static com.xsdq.polaris.common.validation.Preconditions.text;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.inventory.contract.allocation.InventoryAllocation;
import com.xsdq.polaris.application.procurement.command.order.ClosePurchaseOrderCommand;
import com.xsdq.polaris.application.procurement.command.order.CreatePurchaseOrderCommand;
import com.xsdq.polaris.application.procurement.port.PurchaseStorePort;
import com.xsdq.polaris.application.procurement.service.preparation.PurchasePreparation;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.domain.procurement.model.order.OrderLineId;

import java.util.Map;

public class PurchaseOrderAppService {
    private final PurchaseStorePort db;
    private final OperatorContext user;
    private final PurchasePreparation preparation;
    private final InventoryAllocation allocations;

    public PurchaseOrderAppService(
            PurchaseStorePort db,
            OperatorContext user,
            PurchasePreparation preparation,
            InventoryAllocation allocations) {
        this.db = db;
        this.user = user;
        this.preparation = preparation;
        this.allocations = allocations;
    }

    @WriteTransaction
    public long order(CreatePurchaseOrderCommand cmd) {
        var prepared = preparation.prepareOrder(cmd);
        var purchase = prepared.purchase();
        var lines = prepared.lines();
        long id = db.order(purchase, lines, user.currentId().value());
        AuditFacts.change(id, Map.of(), Map.of("code", purchase.code(), "lines", lines.size()));
        return id;
    }

    @WriteTransaction
    public void close(long id, ClosePurchaseOrderCommand cmd) {
        var order = db.load(id).close(cmd.cancelFee());
        for (var line : db.pending(id)) allocations.closeOrderLine(new OrderLineId(line.id()));
        db.progress(id, order, text(cmd.reason(), 255));
        AuditFacts.change(id, Map.of("state", "OPEN"), Map.of("state", order.state()));
    }
}
