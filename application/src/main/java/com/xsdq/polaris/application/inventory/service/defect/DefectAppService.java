package com.xsdq.polaris.application.inventory.service.defect;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;

import static java.math.BigDecimal.ZERO;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.inventory.command.defect.ReportDefectCommand;
import com.xsdq.polaris.application.inventory.command.defect.ResolveDefectCommand;
import com.xsdq.polaris.application.inventory.port.DefectStore;
import com.xsdq.polaris.application.inventory.port.StockOperationStore;
import com.xsdq.polaris.application.inventory.service.movement.StockOperationRecorder;
import com.xsdq.polaris.application.inventory.service.movement.StockWithdrawal;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.domain.inventory.model.batch.Batch;
import com.xsdq.polaris.domain.inventory.model.defect.Defect;
import com.xsdq.polaris.domain.inventory.policy.StockCostPolicy;
import com.xsdq.polaris.domain.inventory.repository.StockRepository;
import com.xsdq.polaris.domain.inventory.repository.StockRepository.Event;
import com.xsdq.polaris.domain.inventory.repository.StockRepository.Source;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DefectAppService {
    private final StockRepository stock;
    private final StockOperationRecorder recorder;
    private final StockWithdrawal withdrawal;
    private final StockOperationStore operations;
    private final DefectStore defectStore;
    private final OperatorContext user;

    public DefectAppService(
            StockRepository stock,
            StockOperationRecorder recorder,
            StockWithdrawal withdrawal,
            StockOperationStore operations,
            DefectStore defectStore,
            OperatorContext user) {
        this.stock = stock;
        this.recorder = recorder;
        this.withdrawal = withdrawal;
        this.operations = operations;
        this.defectStore = defectStore;
        this.user = user;
    }

    @WriteTransaction
    public void defect(ReportDefectCommand op) {
        var rule = stock.lockSku(new SkuId(op.skuId()));
        var qty = rule.quantity(op.qty());
        String reason = text(op.reason(), 255);
        recorder.claim(op.code(), "DEFECT", op.referenceNo(), reason);
        String source = text(op.action(), 20);
        require(Set.of("STORE", "RETURN", "WARRANTY").contains(source), "请选择不良品来源");
        BigDecimal value;
        var supplier = op.supplierId();
        if ("STORE".equals(source)) {
            require(op.batchId() != null, "请选择故障商品批次");
            value =
                    withdrawal.withdraw(
                            rule,
                            op.batchId(),
                            op.materialId(),
                            qty,
                            new Event(
                                    "DEFECT", op.referenceNo(), user.currentId().value(), reason));
            supplier = operations.source(op.batchId());
        } else {
            require(op.batchId() == null, "顾客退回的故障件不能重复扣减在库数量");
            value = StockCostPolicy.calculate(qty, op.unitCost());
        }
        defectStore.defectStart(
                op.code(),
                new Defect(0, op.skuId(), op.batchId(), supplier, qty, value, "STORE"),
                source,
                op.referenceNo(),
                reason,
                user.currentId().value());
    }

    @WriteTransaction
    public void resolve(long id, ResolveDefectCommand op) {
        var rule = stock.lockSku(new SkuId(op.skuId()));
        var defect = defectStore.defect(id);
        require(defect != null && defect.skuId() == op.skuId(), "不良品记录不匹配");
        var reason = text(op.reason(), 255);
        recorder.claim(op.code(), "RESOLVE", op.code(), reason);
        defect = defect.withSupplier(op.supplierId());
        var next = defect.resolve(op.action());
        if ("RESTORE".equals(next.state()) || "REPLACED".equals(next.state())) {
            stock.receive(
                    Batch.create(rule.sku(), defect.qty(), defect.cost()),
                    new Source(next.state(), null, defect.supplierId(), null, null, false),
                    rule.material() ? List.of(defect.qty()) : List.of(),
                    new Event(next.state(), op.code(), user.currentId().value(), reason));
        }
        defectStore.defectUpdate(next);
        var loss =
                "LOSS".equals(next.state())
                        ? defect.cost()
                        : "REFUNDED".equals(next.state())
                                ? defect.cost()
                                        .subtract(
                                                StockCostPolicy.calculate(
                                                        defect.qty(), op.unitCost()))
                                : ZERO;
        defectStore.defectLog(
                id, next.state(), defect.qty(), loss, reason, user.currentId().value());
        AuditFacts.change(id, Map.of("state", defect.state()), Map.of("state", next.state()));
    }
}
