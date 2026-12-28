package com.xsdq.polaris.application.inventory.service.movement;

import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.transaction.ParticipatingWriteTransaction;
import com.xsdq.polaris.domain.inventory.model.batch.Batch;
import com.xsdq.polaris.domain.inventory.model.stock.StockPolicy;
import com.xsdq.polaris.domain.inventory.policy.StockCostPolicy;
import com.xsdq.polaris.domain.inventory.repository.StockRepository;
import com.xsdq.polaris.domain.inventory.repository.StockRepository.Event;
import com.xsdq.polaris.domain.inventory.repository.StockRepository.Source;

import java.math.BigDecimal;
import java.util.List;

public class StockGain {
    private final StockRepository stock;
    private final OperatorContext user;

    public StockGain(StockRepository stock, OperatorContext user) {
        this.stock = stock;
        this.user = user;
    }

    @ParticipatingWriteTransaction
    public void gain(
            StockPolicy rule,
            BigDecimal qty,
            BigDecimal price,
            String code,
            String reason,
            String kind) {
        var batch =
                Batch.create(rule.sku(), rule.quantity(qty), StockCostPolicy.calculate(qty, price));
        stock.receive(
                batch,
                new Source(kind, null, null, null, null, true),
                rule.material() ? List.of(qty) : List.of(),
                new Event(kind, code, user.currentId().value(), reason));
    }
}
