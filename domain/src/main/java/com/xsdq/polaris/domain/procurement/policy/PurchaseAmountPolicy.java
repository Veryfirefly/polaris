package com.xsdq.polaris.domain.procurement.policy;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import java.math.BigDecimal;

public final class PurchaseAmountPolicy {
    private PurchaseAmountPolicy() {}

    public static BigDecimal money(BigDecimal amount) {
        require(
                amount != null && amount.scale() <= 2 && amount.precision() - amount.scale() <= 16,
                "金额须精确到分");
        return amount;
    }
}
