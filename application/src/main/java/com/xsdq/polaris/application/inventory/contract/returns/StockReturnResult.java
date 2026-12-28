package com.xsdq.polaris.application.inventory.contract.returns;

import java.math.BigDecimal;

public record StockReturnResult(
        BigDecimal cost, BigDecimal beforeQuantity, BigDecimal afterQuantity) {}
