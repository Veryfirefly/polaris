package com.xsdq.polaris.application.inventory.contract.reversal;

public interface InventoryReversal {
    void reverseReceipt(ReverseReceiptStockRequest request);
}
