package com.xsdq.polaris.application.inventory.contract.adjustment;

public interface InventoryAdjustment {
    StockCostResult adjustCost(StockCostAdjustment adjustment);
}
