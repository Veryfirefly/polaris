package com.xsdq.polaris.application.inventory.service.reservation;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;

import static java.math.BigDecimal.ZERO;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.inventory.command.reservation.ReleaseReservationCommand;
import com.xsdq.polaris.application.inventory.command.reservation.ReserveStockCommand;
import com.xsdq.polaris.application.inventory.port.ArrivalAllocationStore;
import com.xsdq.polaris.application.inventory.port.InventoryNoticeWriter;
import com.xsdq.polaris.application.inventory.port.PurchaseSupplyReader;
import com.xsdq.polaris.application.inventory.port.ReservationStore;
import com.xsdq.polaris.application.inventory.port.StockOperationStore;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.domain.inventory.model.batch.Batch;
import com.xsdq.polaris.domain.inventory.model.batch.BatchId;
import com.xsdq.polaris.domain.inventory.model.reservation.Reservation;
import com.xsdq.polaris.domain.inventory.model.stock.StockPolicy;
import com.xsdq.polaris.domain.inventory.policy.StockPlan;
import com.xsdq.polaris.domain.inventory.repository.StockRepository;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.util.Map;
import java.util.Set;

public class ReservationAppService {
    private final ReservationStore reservationStore;
    private final ArrivalAllocationStore allocationStore;
    private final StockOperationStore operations;
    private final InventoryNoticeWriter notifications;
    private final PurchaseSupplyReader supplies;
    private final StockRepository stock;
    private final OperatorContext user;

    private final ReservationCoordinator coordinator;
    private final Map<String, Integer> defaultDays;

    public ReservationAppService(
            ReservationStore reservationStore,
            ArrivalAllocationStore allocationStore,
            StockOperationStore operations,
            InventoryNoticeWriter notifications,
            PurchaseSupplyReader supplies,
            StockRepository stock,
            OperatorContext user,
            ReservationCoordinator coordinator,
            Map<String, Integer> defaultDays) {
        this.reservationStore = reservationStore;
        this.allocationStore = allocationStore;
        this.operations = operations;
        this.notifications = notifications;
        this.supplies = supplies;
        this.stock = stock;
        this.user = user;
        this.coordinator = coordinator;
        this.defaultDays = Map.copyOf(defaultDays);
        require(this.defaultDays.values().stream().allMatch(days -> days >= 0), "预占有效期天数不能为负");
    }

    @WriteTransaction
    public void reserve(ReserveStockCommand op) {
        var rule = stock.lockSku(new SkuId(op.skuId()));
        require(rule.enabled(), "停用商品不能预占");
        var qty = rule.quantity(op.qty());
        require(
                op.businessType() != null
                        && Set.of("RETAIL", "REPAIR", "PROJECT").contains(op.businessType()),
                "请选择业务类型");
        require(!"RETAIL".equals(op.businessType()) || op.paid(), "首期零售预订须已付款");
        var ref = text(op.referenceNo(), 96);
        var code = text(op.code(), 64);
        long actor = user.currentId().value();
        operations.claim(code, "RESERVE", ref, actor, op.reason());
        var batches = stock.batches(rule.sku());
        var available = StockPlan.available(batches, reservationStore.floating(op.skuId()));
        Long batch = op.batchId(), material = op.materialId();
        var held = qty.min(available);
        if (rule.material()) {
            var best = StockPlan.select(stock.materials(rule.sku()), material, batch, qty);
            if (best == null) {
                held = ZERO;
                batch = null;
                material = null;
            } else {
                batch = best.batch();
                material = best.id();
            }
        } else {
            require(material == null, "商品不按材料管理");
            if ("FIFO".equals(rule.policy())) require(batch == null, "先进先出商品只能按 SKU 预占");
            if (batch != null) held = held.min(owned(rule, batch).available());
        }
        var until = op.expiresAt();
        var days = defaultDays.getOrDefault(op.businessType(), 0);
        if (until == null && days > 0) until = operations.now().plusDays(days);
        var reservation =
                Reservation.create(
                        code,
                        op.businessType(),
                        ref,
                        op.skuId(),
                        batch,
                        material,
                        qty,
                        held,
                        op.neededAt(),
                        until,
                        op.paid(),
                        actor);
        coordinator.physical(reservation, held);
        reservationStore.saveHold(reservation);
        AuditFacts.change(
                op.skuId(), Map.of(), Map.of("held", held, "shortage", reservation.shortage()));
    }

    private Batch owned(StockPolicy rule, long batch) {
        var selectedBatch = stock.get(new BatchId(batch));
        require(selectedBatch.sku().equals(rule.sku()), "所选批次不属于此商品");
        return selectedBatch;
    }

    @WriteTransaction
    public void release(ReleaseReservationCommand op) {
        require(op.reservationId() != null, "请选择预占记录");
        var rule = stock.lockSku(new SkuId(op.skuId()));
        var reservation = coordinator.active(op.reservationId(), rule);
        var code = text(op.code(), 64);
        operations.claim(
                code,
                op.cancel() ? "CANCEL" : "RELEASE",
                reservation.referenceNo(),
                user.currentId().value(),
                op.reason());
        if (op.cancel()) {
            cancel(reservation, false);
            return;
        }
        if (op.expiresAt() != null) {
            reservationStore.changeHold(reservation.extend(op.expiresAt(), operations.now()));
            return;
        }
        var qty = rule.quantity(op.qty());
        var next = reservation.release(qty);
        coordinator.physical(reservation, qty.negate());
        reservationStore.changeHold(next);
        AuditFacts.change(
                reservation.id(), Map.of("held", reservation.held()), Map.of("held", next.held()));
    }

    private void cancel(Reservation reservation, boolean expired) {
        var next = reservation.cancel(expired);
        coordinator.physical(reservation, reservation.held().negate());
        for (long buyer : supplies.buyers(reservation.id()))
            notifications.notice(reservation.referenceNo(), buyer, "已解除待到货关联，可为其他缺货需求分配");
        allocationStore.unlink(reservation.id());
        reservationStore.changeHold(next);
        notifications.notice(
                reservation.referenceNo(),
                reservation.operatorId(),
                expired ? "预订过期，已释放剩余占用" : "预占已取消，缺货需求已关闭");
        AuditFacts.change(
                reservation.id(),
                Map.of("state", reservation.state()),
                Map.of("state", next.state()));
    }
}
