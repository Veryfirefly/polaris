package com.xsdq.polaris.application.inventory.service.allocation;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;

import static java.math.BigDecimal.ZERO;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.inventory.command.reservation.AllocateArrivalCommand;
import com.xsdq.polaris.application.inventory.contract.allocation.ArrivalAllocationRequest;
import com.xsdq.polaris.application.inventory.contract.allocation.InventoryAllocation;
import com.xsdq.polaris.application.inventory.port.ArrivalAllocationStore;
import com.xsdq.polaris.application.inventory.port.InventoryNoticeWriter;
import com.xsdq.polaris.application.inventory.port.PurchaseSupplyReader;
import com.xsdq.polaris.application.inventory.port.StockOperationStore;
import com.xsdq.polaris.application.inventory.service.reservation.ReservationCoordinator;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.transaction.ParticipatingWriteTransaction;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.domain.inventory.model.batch.BatchId;
import com.xsdq.polaris.domain.inventory.model.stock.StockPolicy;
import com.xsdq.polaris.domain.inventory.policy.StockPlan;
import com.xsdq.polaris.domain.inventory.repository.StockRepository;
import com.xsdq.polaris.domain.procurement.model.order.OrderLineId;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public class ArrivalAllocationAppService implements InventoryAllocation {
    private final ArrivalAllocationStore allocationStore;
    private final StockOperationStore operations;
    private final InventoryNoticeWriter notifications;
    private final PurchaseSupplyReader supplies;
    private final StockRepository stock;
    private final OperatorContext user;
    private final ReservationCoordinator coordinator;

    public ArrivalAllocationAppService(
            ArrivalAllocationStore allocationStore,
            StockOperationStore operations,
            InventoryNoticeWriter notifications,
            PurchaseSupplyReader supplies,
            StockRepository stock,
            OperatorContext user,
            ReservationCoordinator coordinator) {
        this.allocationStore = allocationStore;
        this.operations = operations;
        this.notifications = notifications;
        this.supplies = supplies;
        this.stock = stock;
        this.user = user;
        this.coordinator = coordinator;
    }

    @WriteTransaction
    public void allocate(AllocateArrivalCommand op) {
        require(op.orderLineId() != null && op.reservationId() != null, "请选择采购行和缺货需求");
        var supply = supplies.lockOpenOrderLine(new OrderLineId(op.orderLineId()));
        require(supply != null && supply.skuId() == op.skuId(), "采购行不可用或 SKU 不符");
        var rule = stock.lockSku(new SkuId(op.skuId()));
        var reservation = coordinator.active(op.reservationId(), rule);
        var qty = rule.quantity(op.qty());
        require(!rule.material() || qty.compareTo(reservation.shortage()) == 0, "必须整段覆盖连续长度");
        require(
                supply.remaining()
                                .subtract(allocationStore.pending(supply.id(), null))
                                .compareTo(qty)
                        >= 0,
                "待到货数量不足");
        require(
                reservation
                                .shortage()
                                .subtract(allocationStore.pending(null, reservation.id()))
                                .compareTo(qty)
                        >= 0,
                "缺货数量不足");
        operations.claim(
                text(op.code(), 64),
                "ALLOCATE",
                reservation.referenceNo(),
                user.currentId().value(),
                op.reason());
        allocationStore.link(supply.id(), reservation.id(), qty, user.currentId().value());
    }

    @Override
    @ParticipatingWriteTransaction
    public void closeOrderLine(OrderLineId orderLineId) {
        long lineId = orderLineId.value();
        for (var link : allocationStore.links(lineId)) {
            allocationStore.deliver(link.id(), ZERO, true);
            notifications.notice("采购行 " + lineId, link.operatorId(), "订单关闭，已恢复待采购数量");
        }
    }

    @Override
    @ParticipatingWriteTransaction
    public void allocateArrival(ArrivalAllocationRequest request) {
        long lineId = request.orderLineId().value();
        long batchId = request.batchId().value();
        var actual = request.actualQuantity();
        boolean last = request.lastReceipt();
        var selected = request.allocations();
        var reason = request.reason();
        var links = allocationStore.links(lineId);
        var batch = stock.get(new BatchId(batchId));
        var rule = stock.lockSku(batch.sku());
        var available = actual;
        var requests = new LinkedHashMap<Long, BigDecimal>();
        for (var link : links) {
            var amount = available.min(link.remaining());
            if (rule.material() && amount.compareTo(link.remaining()) < 0) amount = ZERO;
            allocationStore.deliver(link.id(), amount, last);
            if (amount.signum() > 0) requests.merge(link.reservationId(), amount, BigDecimal::add);
            available = available.subtract(amount);
            notifications.notice("采购行 " + lineId, link.operatorId(), "已到货，请查看实际预占及待采购数量");
        }
        var plan = new StockPlan.Arrival(requests, selected);
        if (plan.adjusted()) {
            operations.claim(
                    "ARRIVAL-" + batchId,
                    "DISTRIBUTE",
                    "采购行 " + lineId,
                    user.currentId().value(),
                    text(reason, 255));
            AuditFacts.change(
                    lineId,
                    Map.of("distribution", plan.suggested()),
                    Map.of("distribution", plan.assigned(), "batchId", batchId));
        }
        reserveArrival(batchId, rule, actual, plan, selected != null);
    }

    private void reserveArrival(
            long batchId,
            StockPolicy rule,
            BigDecimal actual,
            StockPlan.Arrival plan,
            boolean explicit) {
        var left = actual;
        for (var allocation : plan.assigned().entrySet()) {
            var reservation = coordinator.active(allocation.getKey(), rule);
            var qty = rule.quantity(allocation.getValue());
            require(
                    qty.compareTo(left) <= 0
                            && qty.add(allocationStore.pending(null, reservation.id()))
                                            .compareTo(reservation.shortage())
                                    <= 0,
                    "分配超过实收或未关联的缺口");
            left = left.subtract(qty);
            Long material = null;
            if (rule.material()) {
                var roll = StockPlan.select(stock.materials(rule.sku()), null, batchId, qty);
                if (roll == null || reservation.shortage().compareTo(qty) != 0) {
                    require(!explicit, "所分配材料无法整段满足需求，请重新选择");
                    continue;
                }
                material = roll.id();
            }
            coordinator.replenish(reservation, batchId, material, qty);
            notifications.notice(
                    reservation.referenceNo(),
                    reservation.operatorId(),
                    "到货已补充预占 " + qty.toPlainString() + " " + rule.base());
        }
    }
}
