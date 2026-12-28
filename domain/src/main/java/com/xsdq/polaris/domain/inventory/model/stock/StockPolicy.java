package com.xsdq.polaris.domain.inventory.model.stock;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.math.BigDecimal;

public record StockPolicy(
        SkuId sku,
        String policy,
        boolean fractional,
        boolean material,
        BigDecimal threshold,
        boolean enabled,
        String base) {
    public BigDecimal quantity(BigDecimal qty) {
        require(
                qty != null
                        && qty.signum() > 0
                        && qty.stripTrailingZeros().scale() <= (fractional ? 6 : 0),
                "请检查基础单位数量和小数位");
        return qty;
    }
}
