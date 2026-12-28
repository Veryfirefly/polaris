package com.xsdq.polaris.domain.inventory.policy;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import static java.math.RoundingMode.HALF_UP;

import java.math.BigDecimal;

public final class StockCostPolicy {
    private StockCostPolicy() {}

    public static BigDecimal calculate(BigDecimal qty, BigDecimal price) {
        require(price != null && price.signum() >= 0 && price.scale() <= 6, "请输入有效的单位成本");
        return price.multiply(qty).setScale(2, HALF_UP);
    }
}
