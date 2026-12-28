package com.xsdq.polaris.application.inventory.contract.receipt;

public interface InventoryReceipt {
    StockReceiptResult receive(StockReceiptRequest request);
}
