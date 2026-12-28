package com.xsdq.polaris.application.inventory.service.reservation;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import com.xsdq.polaris.application.inventory.port.InventoryNoticeWriter;
import com.xsdq.polaris.application.inventory.port.ReservationStore;
import com.xsdq.polaris.application.transaction.ParticipatingWriteTransaction;
import com.xsdq.polaris.domain.inventory.model.batch.Batch;
import com.xsdq.polaris.domain.inventory.model.stock.StockPolicy;
import com.xsdq.polaris.domain.inventory.policy.StockPlan;
import com.xsdq.polaris.domain.inventory.repository.StockRepository;

import java.math.BigDecimal;

public class ReservationReconciliation {
    private final StockRepository stock;
    private final ReservationStore reservationStore;
    private final ReservationCoordinator coordinator;
    private final InventoryNoticeWriter notifications;

    public ReservationReconciliation(
            StockRepository stock,
            ReservationStore reservationStore,
            ReservationCoordinator coordinator,
            InventoryNoticeWriter notifications) {
        this.stock = stock;
        this.reservationStore = reservationStore;
        this.coordinator = coordinator;
        this.notifications = notifications;
    }

    @ParticipatingWriteTransaction
    public void reconcile(
            StockPolicy rule, Batch batch, Long material, BigDecimal loss, boolean allow) {
        var free =
                StockPlan.available(
                                stock.batches(rule.sku()),
                                reservationStore.floating(rule.sku().value()))
                        .min(batch.available());
        if (material != null)
            free =
                    free.min(
                            stock.materials(rule.sku()).stream()
                                    .filter(m -> m.id() == material)
                                    .findFirst()
                                    .orElseThrow(() -> new IllegalArgumentException("材料已变化，请复盘"))
                                    .available());
        var shortage = loss.subtract(free);
        if (shortage.signum() <= 0) return;
        var ids = reservationStore.conflicts(rule.sku().value(), batch.id().value(), material);
        require(allow, "盘亏将影响预占 " + ids + "，请复核并确认转为缺货");
        for (long id : ids) {
            var reservation = coordinator.active(id, rule);
            var amount = material == null ? reservation.held().min(shortage) : reservation.held();
            coordinator.physical(reservation, amount.negate());
            reservationStore.changeHold(reservation.convertToShortage(amount));
            notifications.notice(
                    reservation.referenceNo(),
                    reservation.operatorId(),
                    "盘亏转为缺货 " + amount.toPlainString());
            shortage = shortage.subtract(amount);
            if (shortage.signum() <= 0) break;
        }
    }
}
