package com.xsdq.polaris.application.inventory.port;

import com.xsdq.polaris.application.inventory.dto.IncomingSupplyDTO;
import com.xsdq.polaris.domain.procurement.model.order.OrderLineId;

import java.util.List;

public interface PurchaseSupplyReader {
    IncomingSupplyDTO lockOpenOrderLine(OrderLineId line);

    List<Long> buyers(long hold);
}
