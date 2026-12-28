package com.xsdq.polaris.domain.product.policy;

import static com.xsdq.polaris.domain.product.model.product.Product.*;

import static org.junit.Assert.*;

import static java.math.BigDecimal.ONE;

import org.junit.Test;

import java.util.List;

public class ProductStrategyPolicyTest {
    @Test
    public void reportOnlyAffectedSkusAndKeepOrder() {
        var overridden = impact("A", Strategy.BATCH, true, "有库存");
        var held = impact("B", null, false, "已预占");
        var roll = impact("C", null, true, null);
        ProductStrategyPolicy.checkDefaultChange(Strategy.FIFO, List.of(overridden));
        var failure =
                assertThrows(
                        IllegalArgumentException.class,
                        () ->
                                ProductStrategyPolicy.checkDefaultChange(
                                        Strategy.FIFO, List.of(overridden, held, roll)));
        assertEquals("以下规格不可切换策略：B 已预占、C 已开启余料管理", failure.getMessage());
    }

    private ProductStrategyPolicy.Impact impact(
            String code, Strategy strategy, boolean material, String blocker) {
        var unit = new Unit("米", ONE, ONE, List.of());
        var variant =
                new Variant(
                        new SpuId(1),
                        code,
                        strategy,
                        true,
                        material,
                        null,
                        0,
                        false,
                        true,
                        List.of(unit));
        return new ProductStrategyPolicy.Impact(code, variant, blocker);
    }
}
