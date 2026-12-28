package com.xsdq.polaris.application.product.dto.product;

public record SpecificationImpactDTO(long skuId, long purchases, long flows, long other) {
    public boolean used() {
        return purchases + flows + other > 0;
    }
}
