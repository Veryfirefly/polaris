package com.xsdq.polaris.application.procurement.service.adjustment;

import static com.xsdq.polaris.domain.procurement.policy.PurchaseAmountPolicy.money;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.inventory.contract.adjustment.InventoryAdjustment;
import com.xsdq.polaris.application.inventory.contract.adjustment.StockCostAdjustment;
import com.xsdq.polaris.application.procurement.command.AdjustPurchaseCostCommand;
import com.xsdq.polaris.application.procurement.port.PurchaseStorePort;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.domain.inventory.model.batch.BatchId;

import java.util.Map;

public class PurchaseCostAdjustmentAppService {
    private final PurchaseStorePort db;
    private final OperatorContext user;
    private final InventoryAdjustment adjustments;

    public PurchaseCostAdjustmentAppService(
            PurchaseStorePort db, OperatorContext user, InventoryAdjustment adjustments) {
        this.db = db;
        this.user = user;
        this.adjustments = adjustments;
    }

    @WriteTransaction
    public void adjust(AdjustPurchaseCostCommand cmd) {
        var result =
                adjustments.adjustCost(
                        new StockCostAdjustment(
                                new BatchId(cmd.batchId()),
                                money(cmd.amount()),
                                cmd.code(),
                                cmd.reason()));
        db.adjust(cmd, result.stockDelta(), user.currentId().value());
        AuditFacts.change(cmd.batchId(), Map.of(), Map.of("code", cmd.code()));
    }
}
