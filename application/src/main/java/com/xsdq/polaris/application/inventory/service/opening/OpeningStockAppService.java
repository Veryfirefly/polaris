package com.xsdq.polaris.application.inventory.service.opening;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;

import com.xsdq.polaris.application.inventory.assembler.InventoryAssembler;
import com.xsdq.polaris.application.inventory.command.opening.OpeningStockCommand;
import com.xsdq.polaris.application.inventory.dto.preview.OpeningPreviewDTO;
import com.xsdq.polaris.application.inventory.port.DefectStore;
import com.xsdq.polaris.application.inventory.port.InventorySheetReader;
import com.xsdq.polaris.application.inventory.port.StockOperationStore;
import com.xsdq.polaris.application.inventory.service.movement.StockOperationRecorder;
import com.xsdq.polaris.application.product.contract.sku.SkuLookup;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.transaction.ReadTransaction;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.domain.inventory.model.batch.Batch;
import com.xsdq.polaris.domain.inventory.policy.MaterialReceiptPolicy;
import com.xsdq.polaris.domain.inventory.policy.StockCostPolicy;
import com.xsdq.polaris.domain.inventory.repository.StockRepository;
import com.xsdq.polaris.domain.inventory.repository.StockRepository.Event;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.util.Comparator;
import java.util.List;

public class OpeningStockAppService {
    private final InventorySheetReader sheets;
    private final SkuLookup catalog;
    private final StockOperationStore operations;
    private final StockOperationRecorder recorder;
    private final StockRepository stock;
    private final DefectStore defectStore;
    private final OperatorContext user;

    public OpeningStockAppService(
            InventorySheetReader sheets,
            SkuLookup catalog,
            StockOperationStore operations,
            StockOperationRecorder recorder,
            StockRepository stock,
            DefectStore defectStore,
            OperatorContext user) {
        this.sheets = sheets;
        this.catalog = catalog;
        this.operations = operations;
        this.recorder = recorder;
        this.stock = stock;
        this.defectStore = defectStore;
        this.user = user;
    }

    @ReadTransaction
    public List<OpeningPreviewDTO> preview(byte[] file) {
        return sheets.preview(file, catalog).stream()
                .map(
                        row ->
                                row.error() == null && operations.used(row.input().code())
                                        ? new OpeningPreviewDTO(row.row(), row.input(), "此期初行已导入")
                                        : row)
                .toList();
    }

    @WriteTransaction
    public void opening(List<OpeningStockCommand> rows) {
        require(rows != null && !rows.isEmpty() && rows.size() <= 500, "每次导入 1 至 500 行");
        for (var row :
                rows.stream()
                        .sorted(Comparator.comparingLong(OpeningStockCommand::skuId))
                        .toList()) {
            recorder.claim(row.code(), "OPENING", row.code(), row.reason());
            var rule = stock.lockSku(new SkuId(row.skuId()));
            var amount = StockCostPolicy.calculate(rule.quantity(row.qty()), row.unitCost());
            if (row.defective()) {
                defectStore.defectStart(
                        row.code(),
                        InventoryAssembler.openingDefect(row, amount),
                        "OPENING",
                        row.code(),
                        text(row.reason(), 255),
                        user.currentId().value());
            } else {
                stock.receive(
                        Batch.create(rule.sku(), row.qty(), amount),
                        InventoryAssembler.openingSource(row),
                        MaterialReceiptPolicy.validate(rule, row.qty(), row.lengths()),
                        new Event("OPENING", row.code(), user.currentId().value(), row.reason()));
            }
        }
    }
}
