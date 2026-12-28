package com.xsdq.polaris.application.product.contract.sku;

import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.util.Map;
import java.util.Set;

public interface SkuLookup {
    Map<String, SkuId> findByCodes(Set<String> codes);
}
