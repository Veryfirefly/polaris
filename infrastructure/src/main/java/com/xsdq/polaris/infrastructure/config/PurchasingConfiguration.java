package com.xsdq.polaris.infrastructure.config;

import com.xsdq.polaris.application.inventory.contract.adjustment.InventoryAdjustment;
import com.xsdq.polaris.application.inventory.contract.allocation.InventoryAllocation;
import com.xsdq.polaris.application.inventory.contract.receipt.InventoryReceipt;
import com.xsdq.polaris.application.inventory.contract.returns.InventoryReturn;
import com.xsdq.polaris.application.inventory.contract.reversal.InventoryReversal;
import com.xsdq.polaris.application.procurement.port.PurchaseStorePort;
import com.xsdq.polaris.application.procurement.service.adjustment.PurchaseCostAdjustmentAppService;
import com.xsdq.polaris.application.procurement.service.order.PurchaseOrderAppService;
import com.xsdq.polaris.application.procurement.service.partner.PurchasePartnerAppService;
import com.xsdq.polaris.application.procurement.service.preparation.PurchasePreparation;
import com.xsdq.polaris.application.procurement.service.query.PurchaseQueryAppService;
import com.xsdq.polaris.application.procurement.service.receipt.PurchaseReceiptAppService;
import com.xsdq.polaris.application.procurement.service.receipt.ReceiptReversalAppService;
import com.xsdq.polaris.application.procurement.service.returns.PurchaseReturnAppService;
import com.xsdq.polaris.application.product.contract.sku.SkuTradingPolicy;
import com.xsdq.polaris.application.security.OperatorContext;

import org.springframework.context.annotation.*;

@Configuration
public class PurchasingConfiguration {
    @Bean
    public ReceiptReversalAppService receiptReversalService(
            PurchaseStorePort db, InventoryReversal inventory) {
        return new ReceiptReversalAppService(db, inventory);
    }

    @Bean
    public PurchaseQueryAppService purchaseQueryService(PurchaseStorePort db) {
        return new PurchaseQueryAppService(db);
    }

    @Bean
    public PurchasePartnerAppService purchasePartnerService(PurchaseStorePort db) {
        return new PurchasePartnerAppService(db);
    }

    @Bean
    public PurchasePreparation purchasePreparation(PurchaseStorePort db, SkuTradingPolicy skus) {
        return new PurchasePreparation(db, skus);
    }

    @Bean
    public PurchaseOrderAppService purchaseOrderService(
            PurchaseStorePort db,
            OperatorContext user,
            PurchasePreparation preparation,
            InventoryAllocation allocations) {
        return new PurchaseOrderAppService(db, user, preparation, allocations);
    }

    @Bean
    public PurchaseReceiptAppService purchaseReceiptService(
            PurchaseStorePort db,
            OperatorContext user,
            PurchasePreparation preparation,
            InventoryReceipt receipts,
            InventoryAllocation allocations) {
        return new PurchaseReceiptAppService(db, user, preparation, receipts, allocations);
    }

    @Bean
    public PurchaseReturnAppService purchaseReturnService(
            PurchaseStorePort db, OperatorContext user, InventoryReturn returns) {
        return new PurchaseReturnAppService(db, user, returns);
    }

    @Bean
    public PurchaseCostAdjustmentAppService purchaseCostAdjustmentService(
            PurchaseStorePort db, OperatorContext user, InventoryAdjustment adjustments) {
        return new PurchaseCostAdjustmentAppService(db, user, adjustments);
    }
}
