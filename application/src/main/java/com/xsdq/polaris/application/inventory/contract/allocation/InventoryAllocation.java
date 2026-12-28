package com.xsdq.polaris.application.inventory.contract.allocation;

import com.xsdq.polaris.domain.procurement.model.order.OrderLineId;

public interface InventoryAllocation {
    void closeOrderLine(OrderLineId orderLineId);

    void allocateArrival(ArrivalAllocationRequest request);
}
