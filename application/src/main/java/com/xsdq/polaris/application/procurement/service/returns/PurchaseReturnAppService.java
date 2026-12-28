package com.xsdq.polaris.application.procurement.service.returns;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;
import static com.xsdq.polaris.domain.procurement.policy.PurchaseAmountPolicy.money;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.inventory.contract.returns.InventoryReturn;
import com.xsdq.polaris.application.inventory.contract.returns.StockReturnRequest;
import com.xsdq.polaris.application.procurement.command.PurchaseReturnCommand;
import com.xsdq.polaris.application.procurement.command.settlement.SettlePurchaseReturnCommand;
import com.xsdq.polaris.application.procurement.port.PurchaseStorePort;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.domain.inventory.model.batch.BatchId;
import com.xsdq.polaris.domain.inventory.model.stock.MaterialId;

import java.util.Map;

public class PurchaseReturnAppService {
    private final PurchaseStorePort db;
    private final OperatorContext user;
    private final InventoryReturn returns;

    public PurchaseReturnAppService(
            PurchaseStorePort db, OperatorContext user, InventoryReturn returns) {
        this.db = db;
        this.user = user;
        this.returns = returns;
    }

    @WriteTransaction
    public void returned(PurchaseReturnCommand cmd) {
        require(money(cmd.fee()).signum() >= 0 && money(cmd.agreed()).signum() >= 0, "退货金额不能为负");
        var result =
                returns.returnToSupplier(
                        new StockReturnRequest(
                                new BatchId(cmd.batchId()),
                                cmd.materialId() == null ? null : new MaterialId(cmd.materialId()),
                                cmd.qty(),
                                cmd.code(),
                                cmd.reason()));
        db.returned(cmd, result.cost(), user.currentId().value());
        AuditFacts.change(
                cmd.batchId(),
                Map.of("qty", result.beforeQuantity()),
                Map.of("qty", result.afterQuantity()));
    }

    @WriteTransaction
    public void settle(SettlePurchaseReturnCommand cmd) {
        text(cmd.code(), 64);
        var current = db.lockReturn(cmd.returnId());
        require(current != null, "退货单不存在");
        var result = current.settle(money(cmd.amount()), cmd.method(), cmd.finish(), cmd.reason());
        db.settle(cmd, result, user.currentId().value());
        AuditFacts.change(
                cmd.returnId(),
                Map.of("closed", current.closed()),
                Map.of("closed", result.closed()));
    }
}
