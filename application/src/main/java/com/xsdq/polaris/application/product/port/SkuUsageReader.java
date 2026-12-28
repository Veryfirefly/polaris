package com.xsdq.polaris.application.product.port;

import com.xsdq.polaris.application.product.dto.product.SpecificationImpactDTO;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.util.List;

public interface SkuUsageReader {
    /** 返回当前阻止规格变更的库存事实，允许变更时返回 null。 */
    String blockingStock(SkuId skuId);

    /** spuId 为空时用于商品总览，指定时仅返回该商品的规格使用情况。 */
    List<SpecificationImpactDTO> usage(Long spuId);
}
