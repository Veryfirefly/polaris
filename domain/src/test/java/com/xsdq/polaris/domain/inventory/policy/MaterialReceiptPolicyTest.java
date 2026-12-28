package com.xsdq.polaris.domain.inventory.policy;

import static org.junit.Assert.*;

import static java.math.BigDecimal.*;

import com.xsdq.polaris.domain.inventory.model.stock.StockPolicy;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.List;

public class MaterialReceiptPolicyTest {
    private final StockPolicy roll =
            new StockPolicy(new SkuId(1), "BATCH", true, true, null, true, "米");
    private final StockPolicy pieces =
            new StockPolicy(new SkuId(2), "FIFO", false, false, null, true, "件");

    @Test
    public void validatesEachRollAndRequiresTheExactTotal() {
        var lengths = List.of(new BigDecimal("1.25"), new BigDecimal("8.750"));
        assertEquals(lengths, MaterialReceiptPolicy.validate(roll, TEN, lengths));
        assertEquals(
                "每卷或每根长度之和必须等于实收数量",
                assertThrows(
                                IllegalArgumentException.class,
                                () -> MaterialReceiptPolicy.validate(roll, ONE, lengths))
                        .getMessage());
        assertEquals(
                "请检查基础单位数量和小数位",
                assertThrows(
                                IllegalArgumentException.class,
                                () -> MaterialReceiptPolicy.validate(roll, ONE, List.of(ZERO, ONE)))
                        .getMessage());
    }

    @Test
    public void nonMaterialStockCannotCarryLengthsOrFractionalPieces() {
        assertTrue(MaterialReceiptPolicy.validate(pieces, ONE, null).isEmpty());
        assertEquals(
                "该商品不管理余料",
                assertThrows(
                                IllegalArgumentException.class,
                                () -> MaterialReceiptPolicy.validate(pieces, ONE, List.of(ONE)))
                        .getMessage());
        assertThrows(IllegalArgumentException.class, () -> pieces.quantity(new BigDecimal("0.1")));
    }
}
