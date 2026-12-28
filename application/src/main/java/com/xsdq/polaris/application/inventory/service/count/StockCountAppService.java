package com.xsdq.polaris.application.inventory.service.count;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.inventory.command.count.ConfirmStockCountCommand;
import com.xsdq.polaris.application.inventory.command.count.ConfirmStockCountLineCommand;
import com.xsdq.polaris.application.inventory.command.count.StartStockCountCommand;
import com.xsdq.polaris.application.inventory.dto.StockCountSnapshotDTO;
import com.xsdq.polaris.application.inventory.dto.preview.StockCountPreviewDTO;
import com.xsdq.polaris.application.inventory.port.DefectStore;
import com.xsdq.polaris.application.inventory.port.InventoryQueryReader;
import com.xsdq.polaris.application.inventory.port.InventorySheetReader;
import com.xsdq.polaris.application.inventory.port.StockCountStore;
import com.xsdq.polaris.application.inventory.port.StockOperationStore;
import com.xsdq.polaris.application.inventory.service.movement.StockGain;
import com.xsdq.polaris.application.inventory.service.movement.StockOperationRecorder;
import com.xsdq.polaris.application.inventory.service.movement.StockWithdrawal;
import com.xsdq.polaris.application.inventory.service.reservation.ReservationReconciliation;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.transaction.ReadTransaction;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.domain.inventory.model.batch.BatchId;
import com.xsdq.polaris.domain.inventory.model.stock.StockPolicy;
import com.xsdq.polaris.domain.inventory.repository.StockRepository;
import com.xsdq.polaris.domain.inventory.repository.StockRepository.Event;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

public class StockCountAppService {
    private final StockCountStore countStore;
    private final InventoryQueryReader queries;
    private final InventorySheetReader sheets;
    private final StockRepository stock;
    private final DefectStore defectStore;
    private final StockOperationStore operations;
    private final StockOperationRecorder recorder;
    private final StockGain gains;
    private final StockWithdrawal withdrawal;
    private final ReservationReconciliation reconciliation;
    private final OperatorContext user;

    public StockCountAppService(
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
        this.countStore = countStore;
        this.queries = queries;
        this.sheets = sheets;
        this.stock = stock;
        this.defectStore = defectStore;
        this.operations = operations;
        this.recorder = recorder;
        this.gains = gains;
        this.withdrawal = withdrawal;
        this.reconciliation = reconciliation;
        this.user = user;
    }

    @WriteTransaction
    public void count(StartStockCountCommand input) {
        recorder.claim(input.code(), "COUNT", input.code(), null);
        require(countStore.countStart(input, user.currentId().value()) > 0, "未找到可盘点的库存");
    }

    @WriteTransaction
    public void confirm(long id, ConfirmStockCountCommand input) {
        confirmLine(id, input);
    }

    @ReadTransaction
    public List<StockCountPreviewDTO> previewCounts(byte[] file) {
        var pending = new HashSet<Long>();
        for (var row : queries.counts())
            if ("OPEN".equals(row.get("state"))) pending.add(((Number) row.get("id")).longValue());
        return sheets.counts(file, pending);
    }

    @WriteTransaction
    public void confirmAll(List<ConfirmStockCountLineCommand> rows) {
        require(rows != null && !rows.isEmpty() && rows.size() <= 500, "每次确认 1 至 500 行");
        require(rows.stream().allMatch(row -> row != null && row.result() != null), "盘点明细不能为空");
        for (var row :
                rows.stream()
                        .sorted(Comparator.comparingLong(ConfirmStockCountLineCommand::id))
                        .toList()) confirmLine(row.id(), row.result());
    }

    private void confirmLine(long id, ConfirmStockCountCommand input) {
        var snapshot = countStore.snapshot(id);
        require(snapshot != null && "OPEN".equals(snapshot.state()), "该行已盘点或不存在");
        var rule = stock.lockSku(new SkuId(snapshot.skuId()));
        var now = operations.now();
        var time = input.countedAt() == null ? now : input.countedAt();
        require(!time.isBefore(snapshot.createdAt()) && !time.isAfter(now), "清点时间须介于快照和当前时刻之间");
        var qty = input.actual();
        require(qty != null && qty.signum() >= 0, "实盘数量不能为负");
        if (qty.signum() != 0) rule.quantity(qty);
        var expected = snapshot.snapshot().add(countStore.delta(snapshot, time));
        if (snapshot.defectId() != null) {
            require(!defectStore.defectChanged(snapshot), "不良品已流转，请重新盘点");
            expected = snapshot.snapshot();
        }
        var diff = qty.subtract(expected);
        if (diff.signum() != 0) {
            var note = text(input.reason(), 255);
            if (snapshot.defectId() != null) {
                reconcileDefect(snapshot, qty, diff, note);
            } else if (diff.signum() > 0) {
                gains.gain(rule, diff, input.unitCost(), snapshot.code(), note, "COUNT_GAIN");
            } else {
                postLoss(rule, snapshot, diff.negate(), input.releaseConflicts(), note);
            }
        }
        require(
                countStore.countFinish(
                                id, expected, qty, time, input.reason(), user.currentId().value())
                        == 1,
                "请重新盘点");
        AuditFacts.change(id, Map.of("quantity", expected), Map.of("quantity", qty));
    }

    private void reconcileDefect(
            StockCountSnapshotDTO snapshot, BigDecimal actual, BigDecimal difference, String note) {
        var defect = defectStore.defect(snapshot.defectId());
        require(defect.inStore() && !defectStore.defectChanged(snapshot), "不良品已流转，请重新盘点");
        var next = defect.reconcileCount(actual);
        defectStore.defectUpdate(next);
        defectStore.defectLog(
                defect.id(),
                "COUNT",
                difference,
                next.cost().subtract(defect.cost()),
                note,
                user.currentId().value());
    }

    private void postLoss(
            StockPolicy rule,
            StockCountSnapshotDTO snapshot,
            BigDecimal loss,
            boolean releaseConflicts,
            String note) {
        var batch = stock.get(new BatchId(snapshot.batchId()));
        require(batch.qty().compareTo(loss) >= 0, "当前库存已变化，请复盘");
        reconciliation.reconcile(rule, batch, snapshot.materialId(), loss, releaseConflicts);
        withdrawal.withdraw(
                rule,
                snapshot.batchId(),
                snapshot.materialId(),
                loss,
                new Event("COUNT_LOSS", snapshot.code(), user.currentId().value(), note));
    }
}
