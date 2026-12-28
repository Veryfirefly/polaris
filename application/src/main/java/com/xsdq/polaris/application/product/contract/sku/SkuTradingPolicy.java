package com.xsdq.polaris.application.product.contract.sku;

import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.math.BigDecimal;

public interface SkuTradingPolicy {
    /** 写用例按 SKU 标识升序获取快照，直至提交前持有对应的锁。 */
    SkuSnapshot lockSku(SkuId id);

    BigDecimal factor(SkuId id, String unit);
}
