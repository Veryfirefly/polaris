package com.xsdq.polaris.infrastructure.config;

import com.xsdq.polaris.application.inventory.port.ArrivalAllocationStore;
import com.xsdq.polaris.application.inventory.port.DefectStore;
import com.xsdq.polaris.application.inventory.port.InventoryNoticeWriter;
import com.xsdq.polaris.application.inventory.port.InventoryQueryReader;
import com.xsdq.polaris.application.inventory.port.InventorySheetReader;
import com.xsdq.polaris.application.inventory.port.PurchaseSupplyReader;
import com.xsdq.polaris.application.inventory.port.ReservationStore;
import com.xsdq.polaris.application.inventory.port.StockCountStore;
import com.xsdq.polaris.application.inventory.port.StockOperationStore;
import com.xsdq.polaris.application.inventory.service.adjustment.StockAdjustmentAppService;
import com.xsdq.polaris.application.inventory.service.allocation.ArrivalAllocationAppService;
import com.xsdq.polaris.application.inventory.service.correction.StockCorrectionAppService;
import com.xsdq.polaris.application.inventory.service.count.StockCountAppService;
import com.xsdq.polaris.application.inventory.service.defect.DefectAppService;
import com.xsdq.polaris.application.inventory.service.issue.StockIssueAppService;
import com.xsdq.polaris.application.inventory.service.movement.StockGain;
import com.xsdq.polaris.application.inventory.service.movement.StockOperationRecorder;
import com.xsdq.polaris.application.inventory.service.movement.StockWithdrawal;
import com.xsdq.polaris.application.inventory.service.opening.OpeningStockAppService;
import com.xsdq.polaris.application.inventory.service.query.InventoryQueryAppService;
import com.xsdq.polaris.application.inventory.service.receipt.StockReceiptAppService;
import com.xsdq.polaris.application.inventory.service.reservation.ReservationAppService;
import com.xsdq.polaris.application.inventory.service.reservation.ReservationCoordinator;
import com.xsdq.polaris.application.inventory.service.reservation.ReservationReconciliation;
import com.xsdq.polaris.application.inventory.service.reversal.StockReversalAppService;
import com.xsdq.polaris.application.product.contract.sku.SkuLookup;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.domain.inventory.repository.StockRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;

import java.util.Map;

@Configuration
public class InventoryConfiguration {
    @Bean
    public ReservationAppService reservations(
            ReservationStore reservationStore,
            ArrivalAllocationStore allocationStore,
            StockOperationStore operations,
            InventoryNoticeWriter notifications,
            PurchaseSupplyReader supplies,
            StockRepository stock,
            OperatorContext operator,
            ReservationCoordinator coordinator,
            @Value("${polaris.inventory.hold-days.retail:0}") int retail,
            @Value("${polaris.inventory.hold-days.repair:0}") int repair,
            @Value("${polaris.inventory.hold-days.project:0}") int project) {
        return new ReservationAppService(
                reservationStore,
                allocationStore,
                operations,
                notifications,
                supplies,
                stock,
                operator,
                coordinator,
                Map.of("RETAIL", retail, "REPAIR", repair, "PROJECT", project));
    }

    @Bean
    public StockReceiptAppService stockReceiptService(StockRepository stock, OperatorContext user) {
        return new StockReceiptAppService(stock, user);
    }

    @Bean
    public StockAdjustmentAppService stockAdjustmentService(
            StockRepository stock, OperatorContext user) {
        return new StockAdjustmentAppService(stock, user);
    }

    @Bean
    public StockReversalAppService stockReversalService(
            StockRepository stock, StockOperationStore operations, OperatorContext user) {
        return new StockReversalAppService(stock, operations, user);
    }

    @Bean
    public StockWithdrawal stockWithdrawal(
            StockRepository stock,
            ReservationStore reservationStore,
            InventoryNoticeWriter notifications) {
        return new StockWithdrawal(stock, reservationStore, notifications);
    }

    @Bean
    public StockGain stockGain(StockRepository stock, OperatorContext user) {
        return new StockGain(stock, user);
    }

    @Bean
    public StockOperationRecorder stockOperationRecorder(
            StockOperationStore operations, OperatorContext user) {
        return new StockOperationRecorder(operations, user);
    }

    @Bean
    public InventoryQueryAppService inventoryQueryService(
            InventoryQueryReader queries, OperatorContext user) {
        return new InventoryQueryAppService(queries, user);
    }

    @Bean
    public OpeningStockAppService openingStockService(
            InventorySheetReader sheets,
            SkuLookup catalog,
            StockOperationStore operations,
            StockOperationRecorder recorder,
            StockRepository stock,
            DefectStore defectStore,
            OperatorContext user) {
        return new OpeningStockAppService(
                sheets, catalog, operations, recorder, stock, defectStore, user);
    }

    @Bean
    public StockIssueAppService stockIssueService(
            StockRepository stock,
            StockOperationRecorder recorder,
            ReservationCoordinator holds,
            StockWithdrawal withdrawal,
            OperatorContext user) {
        return new StockIssueAppService(stock, recorder, holds, withdrawal, user);
    }

    @Bean
    public StockCountAppService stockCountService(
            StockCountStore countStore,
            InventoryQueryReader queries,
            InventorySheetReader sheets,
            StockRepository stock,
            DefectStore defectStore,
            StockOperationStore operations,
            StockOperationRecorder recorder,
            StockGain gains,
            StockWithdrawal withdrawal,
            ReservationReconciliation reconciliation,
            OperatorContext user) {
        return new StockCountAppService(
                countStore,
                queries,
                sheets,
                stock,
                defectStore,
                operations,
                recorder,
                gains,
                withdrawal,
                reconciliation,
                user);
    }

    @Bean
    public DefectAppService defectService(
            StockRepository stock,
            StockOperationRecorder recorder,
            StockWithdrawal withdrawal,
            StockOperationStore operations,
            DefectStore defectStore,
            OperatorContext user) {
        return new DefectAppService(stock, recorder, withdrawal, operations, defectStore, user);
    }

    @Bean
    public StockCorrectionAppService stockCorrectionService(
            StockRepository stock,
            StockOperationStore operations,
            StockOperationRecorder recorder,
            StockWithdrawal withdrawal,
            StockGain gains,
            OperatorContext user) {
        return new StockCorrectionAppService(stock, operations, recorder, withdrawal, gains, user);
    }

    @Bean
    public ReservationCoordinator reservationCoordinator(
            ReservationStore reservationStore, StockRepository stock) {
        return new ReservationCoordinator(reservationStore, stock);
    }

    @Bean
    public ReservationReconciliation reservationReconciliation(
            StockRepository stock,
            ReservationStore reservationStore,
            ReservationCoordinator coordinator,
            InventoryNoticeWriter notifications) {
        return new ReservationReconciliation(stock, reservationStore, coordinator, notifications);
    }

    @Bean
    public ArrivalAllocationAppService arrivalAllocationService(
            ArrivalAllocationStore allocationStore,
            StockOperationStore operations,
            InventoryNoticeWriter notifications,
            PurchaseSupplyReader supplies,
            StockRepository stock,
            OperatorContext user,
            ReservationCoordinator coordinator) {
        return new ArrivalAllocationAppService(
                allocationStore, operations, notifications, supplies, stock, user, coordinator);
    }
}
