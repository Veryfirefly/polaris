package com.xsdq.polaris.domain.product.model.product;

import static com.xsdq.polaris.domain.product.model.product.Product.*;

import static org.junit.Assert.*;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.List;

public class ProductTest {
    @Test
    public void packagingPriceAndBarcodesAreIndependent() {
        var pack = new Unit("盒", BigDecimal.TEN, BigDecimal.valueOf(140), List.of("123", "234"));
        assertEquals(BigDecimal.valueOf(140), pack.sellingPrice(BigDecimal.valueOf(17)));
        var box = new Unit("箱", BigDecimal.valueOf(100), null, List.of());
        assertEquals(
                0, BigDecimal.valueOf(1500).compareTo(box.sellingPrice(BigDecimal.valueOf(15))));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new Variant(
                                new SpuId(1),
                                "白",
                                null,
                                false,
                                false,
                                null,
                                0,
                                false,
                                true,
                                List.of(
                                        new Unit(
                                                "个",
                                                BigDecimal.ONE,
                                                BigDecimal.ONE,
                                                List.of("123")),
                                        pack)));
    }

    @Test
    public void serviceAndFifoCannotHoldCutMaterials() {
        var roll =
                new Variant(
                        new SpuId(1),
                        "2.5",
                        null,
                        true,
                        true,
                        null,
                        0,
                        false,
                        true,
                        List.of(new Unit("米", BigDecimal.ONE, BigDecimal.ONE, List.of())));
        assertThrows(
                IllegalArgumentException.class,
                () -> Product.create("线", 1, null, Kind.GOODS, Strategy.FIFO).checkVariant(roll));
        assertThrows(
                IllegalArgumentException.class,
                () -> Product.create("安装", 1, null, Kind.SERVICE, null).checkVariant(roll));
        Product.create("线", 1, null, Kind.GOODS, Strategy.BATCH).checkVariant(roll);
    }

    @Test
    public void productKindAndBaseUnitCannotBeRewritten() {
        var product = Product.create("排插", 1, null, Kind.GOODS, Strategy.FIFO);
        var service = Product.create("维修", 1, null, Kind.SERVICE, null);
        assertThrows(IllegalArgumentException.class, () -> product.changesDefaultStrategy(service));
        var before = variant("件", null, false);
        assertThrows(
                IllegalArgumentException.class,
                () -> before.requiresEmptyStock(variant("盒", null, false), Strategy.FIFO));
        assertFalse(before.requiresEmptyStock(variant("件", Strategy.FIFO, false), Strategy.FIFO));
        assertTrue(before.requiresEmptyStock(variant("件", Strategy.BATCH, false), Strategy.FIFO));
        assertTrue(before.requiresEmptyStock(variant("件", null, true), Strategy.FIFO));
    }

    private Variant variant(String unit, Strategy strategy, boolean fractional) {
        return new Variant(
                new SpuId(1),
                "默认",
                strategy,
                fractional,
                false,
                null,
                0,
                false,
                true,
                List.of(new Unit(unit, BigDecimal.ONE, BigDecimal.TEN, List.of())));
    }
}
