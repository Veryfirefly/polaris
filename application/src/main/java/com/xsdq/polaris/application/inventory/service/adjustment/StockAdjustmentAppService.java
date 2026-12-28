package com.xsdq.polaris.application.inventory.service.adjustment;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;

import com.xsdq.polaris.application.inventory.contract.adjustment.InventoryAdjustment;
import com.xsdq.polaris.application.inventory.contract.adjustment.StockCostAdjustment;
import com.xsdq.polaris.application.inventory.contract.adjustment.StockCostResult;
import com.xsdq.polaris.application.inventory.contract.returns.InventoryReturn;
import com.xsdq.polaris.application.inventory.contract.returns.StockReturnRequest;
import com.xsdq.polaris.application.inventory.contract.returns.StockReturnResult;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.transaction.ParticipatingWriteTransaction;
import com.xsdq.polaris.domain.inventory.repository.StockRepository;

import java.math.BigDecimal;
import java.util.Objects;

public class StockAdjustmentAppService implements InventoryAdjustment, InventoryReturn {
    private final StockRepository stock;
    private final OperatorContext user;

    public StockAdjustmentAppService(StockRepository stock, OperatorContext user) {
        this.stock = stock;
        this.user = user;
    }

    @Override
    @ParticipatingWriteTransaction
    public StockReturnResult returnToSupplier(StockReturnRequest request) {
        var id = request.batchId();
        var rule = stock.lockSku(stock.get(id).sku());
        var batch = stock.get(id);
        var qty = rule.quantity(request.quantity());
        Long materialId = request.materialId() == null ? null : request.materialId().value();
        if (rule.material()) {
            var material =
                    stock.materials(batch.sku()).stream()
                            .filter(
                                    m ->
                                            Objects.equals(m.id(), materialId)
                                                    && m.batch() == id.value())
                            .findFirst()
                            .orElseThrow(() -> new IllegalArgumentException("请指定原材料编号"));
            stock.update(material.change(qty, BigDecimal.ZERO));
        } else require(materialId == null, "商品未启用材料管理");
        var movement = batch.issue(qty);
        stock.post(movement, materialId, event("RETURN", request.code(), request.reason()));
        return new StockReturnResult(
                movement.amount().negate(), batch.qty(), movement.next().qty());
    }

    @Override
    @ParticipatingWriteTransaction
    public StockCostResult adjustCost(StockCostAdjustment adjustment) {
        var id = adjustment.batchId();
        stock.lockSku(stock.get(id).sku());
        var movement = stock.get(id).adjust(adjustment.amount());
        stock.post(movement, null, event("ADJUST", adjustment.code(), adjustment.reason()));
        return new StockCostResult(movement.amount());
    }

    private StockRepository.Event event(String action, String code, String reason) {
        return new StockRepository.Event(
                action, text(code, 64), user.currentId().value(), text(reason, 255));
    }
}
