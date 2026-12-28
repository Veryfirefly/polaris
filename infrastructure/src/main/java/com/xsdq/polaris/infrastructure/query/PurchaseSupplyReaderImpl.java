package com.xsdq.polaris.infrastructure.query;

import com.xsdq.polaris.application.inventory.dto.IncomingSupplyDTO;
import com.xsdq.polaris.application.inventory.port.PurchaseSupplyReader;
import com.xsdq.polaris.application.transaction.ParticipatingWriteTransaction;
import com.xsdq.polaris.domain.procurement.model.order.OrderLineId;
import com.xsdq.polaris.infrastructure.mapper.InventoryMapper;

import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class PurchaseSupplyReaderImpl implements PurchaseSupplyReader {
    private final InventoryMapper db;

    public PurchaseSupplyReaderImpl(InventoryMapper db) {
        this.db = db;
    }

    @Override
    @ParticipatingWriteTransaction
    public IncomingSupplyDTO lockOpenOrderLine(OrderLineId line) {
        return db.supply(line.value());
    }

    @Override
    public List<Long> buyers(long hold) {
        return db.buyers(hold);
    }
}
