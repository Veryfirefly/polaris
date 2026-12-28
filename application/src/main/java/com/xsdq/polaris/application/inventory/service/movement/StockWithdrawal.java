package com.xsdq.polaris.application.inventory.service.movement;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import static java.math.BigDecimal.ZERO;

import com.xsdq.polaris.application.inventory.port.InventoryNoticeWriter;
import com.xsdq.polaris.application.inventory.port.ReservationStore;
import com.xsdq.polaris.application.transaction.ParticipatingWriteTransaction;
import com.xsdq.polaris.domain.inventory.model.stock.StockPolicy;
import com.xsdq.polaris.domain.inventory.policy.StockPlan;
import com.xsdq.polaris.domain.inventory.repository.StockRepository;
import com.xsdq.polaris.domain.inventory.repository.StockRepository.Event;

import java.math.BigDecimal;

public class StockWithdrawal {
    private final StockRepository stock;
    private final ReservationStore reservationStore;
    private final InventoryNoticeWriter notifications;

    public StockWithdrawal(
            StockRepository stock,
            ReservationStore reservationStore,
            InventoryNoticeWriter notifications) {
        this.stock = stock;
        this.reservationStore = reservationStore;
        this.notifications = notifications;
    }

    @ParticipatingWriteTransaction
    public BigDecimal withdraw(
            StockPolicy rule, Long batch, Long material, BigDecimal qty, Event event) {
        rule.quantity(qty);
        if (rule.material()) {
            var selected = StockPlan.select(stock.materials(rule.sku()), material, batch, qty);
            require(selected != null, "没有满足连续长度的材料，请复核材料编号");
            material = selected.id();
            batch = selected.batch();
            var rest = selected.change(qty, ZERO);
            stock.update(rest);
            if (rule.threshold() != null
                    && rest.qty().signum() > 0
                    && rest.qty().compareTo(rule.threshold()) < 0)
                notifications.notice(
                        event.reference(),
                        event.operator(),
                        "材料 " + material + " 余量 " + rest.qty() + "，请保留或单独报损");
        } else require(material == null, "该规格未启用独立余料管理");
        require(batch != null || "FIFO".equals(rule.policy()), "请指定实际出库批次");
        var moves =
                StockPlan.issue(
                        stock.batches(rule.sku()),
                        batch,
                        qty,
                        reservationStore.floating(rule.sku().value()));
        BigDecimal amount = ZERO;
        for (var move : moves) {
            stock.post(move, material, event);
            amount = amount.subtract(move.amount());
        }
        return amount;
    }
}
