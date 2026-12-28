package com.xsdq.polaris.infrastructure.query;

import com.xsdq.polaris.application.product.dto.product.SpecificationImpactDTO;
import com.xsdq.polaris.application.product.port.SkuUsageReader;
import com.xsdq.polaris.domain.product.model.product.SkuId;
import com.xsdq.polaris.infrastructure.mapper.ProfileMapper;
import com.xsdq.polaris.infrastructure.mapper.StockMapper;

import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class SkuUsageReaderImpl implements SkuUsageReader {
    private final StockMapper stock;
    private final ProfileMapper profiles;

    public SkuUsageReaderImpl(StockMapper stock, ProfileMapper profiles) {
        this.stock = stock;
        this.profiles = profiles;
    }

    @Override
    public List<SpecificationImpactDTO> usage(Long spuId) {
        return profiles.usage(spuId);
    }

    @Override
    public String blockingStock(SkuId skuId) {
        return stock.blocked(skuId.value());
    }
}
