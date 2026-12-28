package com.xsdq.polaris.application.inventory.service.correction;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;

import com.xsdq.polaris.application.inventory.command.stock.CorrectStockCommand;
import com.xsdq.polaris.application.inventory.command.stock.ReverseStockCommand;
import com.xsdq.polaris.application.inventory.port.StockOperationStore;
import com.xsdq.polaris.application.inventory.service.movement.StockGain;
import com.xsdq.polaris.application.inventory.service.movement.StockOperationRecorder;
import com.xsdq.polaris.application.inventory.service.movement.StockWithdrawal;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.domain.inventory.model.batch.BatchId;
import com.xsdq.polaris.domain.inventory.policy.StockReversalPolicy;
import com.xsdq.polaris.domain.inventory.repository.StockRepository;
import com.xsdq.polaris.domain.inventory.repository.StockRepository.Event;
import com.xsdq.polaris.domain.product.model.product.SkuId;

public class StockCorrectionAppService {
    private final StockRepository stock;
    private final StockOperationStore operations;
    private final StockOperationRecorder recorder;
    private final StockWithdrawal withdrawal;
    private final StockGain gains;
    private final OperatorContext user;

    public StockCorrectionAppService(
            StockRepository stock,
            StockOperationStore operations,
            StockOperationRecorder recorder,
            StockWithdrawal withdrawal,
            StockGain gains,
            OperatorContext user) {
        this.stock = stock;
        this.operations = operations;
        this.recorder = recorder;
        this.withdrawal = withdrawal;
        this.gains = gains;
        this.user = user;
    }

    @WriteTransaction
    public void correct(CorrectStockCommand op) {
        var rule = stock.lockSku(new SkuId(op.skuId()));
        var qty = op.qty();
        require(qty != null && qty.signum() != 0, "请输入增减数量");
        var action = qty.signum() > 0 ? "GAIN" : "LOSS".equals(op.action()) ? "LOSS" : "CORRECT";
        recorder.claim(op.code(), action, op.code(), text(op.reason(), 255));
        if (qty.signum() > 0) gains.gain(rule, qty, op.unitCost(), op.code(), op.reason(), action);
        else
            withdrawal.withdraw(
                    rule,
                    op.batchId(),
                    op.materialId(),
                    qty.negate(),
                    new Event(action, op.code(), user.currentId().value(), op.reason()));
    }

    @WriteTransaction
    public void reverse(ReverseStockCommand op) {
        String reason = text(op.reason(), 255);
        var rule = stock.lockSku(new SkuId(op.skuId()));
        require(op.flowId() != null, "请选择原始流水");
        var original = operations.flow(op.flowId());
        StockReversalPolicy.checkOriginal(
                original == null
                        ? null
                        : new StockReversalPolicy.Original(
                                original.id(),
                                original.latest(),
                                original.reversed(),
                                original.action()));
        var batch = stock.get(new BatchId(original.batchId()));
        StockReversalPolicy.checkBatch(batch, rule);
        StockReversalPolicy.checkFlowCount(operations.openingFlows(original.referenceNo()).size());
        recorder.claim(op.code(), "REVERSE", original.referenceNo(), reason);
        operations.reverse(original.id(), op.code());
        var event = new Event("REVERSE", op.code(), user.currentId().value(), reason);
        if (original.qty().signum() > 0)
            withdrawal.withdraw(rule, original.batchId(), null, original.qty(), event);
        else stock.post(batch.reverseIssue(original.qty(), original.cost()), null, event);
    }
}
