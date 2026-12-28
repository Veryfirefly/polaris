package com.xsdq.polaris.application.inventory.service.issue;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;

import com.xsdq.polaris.application.inventory.command.stock.IssueStockCommand;
import com.xsdq.polaris.application.inventory.service.movement.StockOperationRecorder;
import com.xsdq.polaris.application.inventory.service.movement.StockWithdrawal;
import com.xsdq.polaris.application.inventory.service.reservation.ReservationCoordinator;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.domain.inventory.repository.StockRepository;
import com.xsdq.polaris.domain.inventory.repository.StockRepository.Event;
import com.xsdq.polaris.domain.product.model.product.SkuId;

public class StockIssueAppService {
    private final StockRepository stock;
    private final StockOperationRecorder recorder;
    private final ReservationCoordinator holds;
    private final StockWithdrawal withdrawal;
    private final OperatorContext user;

    public StockIssueAppService(
            StockRepository stock,
            StockOperationRecorder recorder,
            ReservationCoordinator holds,
            StockWithdrawal withdrawal,
            OperatorContext user) {
        this.stock = stock;
        this.recorder = recorder;
        this.holds = holds;
        this.withdrawal = withdrawal;
        this.user = user;
    }

    @WriteTransaction
    public void issue(IssueStockCommand op) {
        var rule = stock.lockSku(new SkuId(op.skuId()));
        var quantity = rule.quantity(op.qty());
        var event =
                new Event(
                        "ISSUE", text(op.referenceNo(), 96), user.currentId().value(), op.reason());
        recorder.claim(op.code(), event.action(), event.reference(), op.reason());
        Long batch = op.batchId(), material = op.materialId();
        require(!"FIFO".equals(rule.policy()) || batch == null, "先进先出商品由系统选择批次");
        if (op.reservationId() != null) {
            var reservation = holds.consume(op.reservationId(), rule, quantity, event.reference());
            if (reservation.batchId() != null) batch = reservation.batchId();
            if (reservation.materialId() != null) material = reservation.materialId();
        }
        withdrawal.withdraw(rule, batch, material, quantity, event);
    }
}
