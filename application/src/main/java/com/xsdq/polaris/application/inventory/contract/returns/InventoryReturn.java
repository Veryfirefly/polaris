package com.xsdq.polaris.application.inventory.contract.returns;

public interface InventoryReturn {
    StockReturnResult returnToSupplier(StockReturnRequest request);
}
