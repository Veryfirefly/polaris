package com.xsdq.polaris.domain.inventory.policy;

import static org.junit.Assert.*;

import static java.math.BigDecimal.*;

import com.xsdq.polaris.domain.inventory.model.batch.Batch;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import org.junit.Test;

public class StockReversalPolicyTest {
    @Test
    public void reverseRestoresExactSignedAmountsAndHolds() {
        var batch = Batch.create(new SkuId(1), valueOf(3), valueOf(1000, 2)).reserve(ONE);
        var issued = batch.issue(ONE);
        var reversed = issued.next().reverseIssue(issued.quantity(), issued.amount());
        assertEquals(batch, reversed.next());
        assertEquals(valueOf(333, 2), reversed.amount());
        assertEquals(ONE, reversed.quantity());
    }

    @Test
    public void rejectChangesToHistoricalOrMultiLineOperations() {
        StockReversalPolicy.checkOriginal(new StockReversalPolicy.Original(1, 1, false, "OPENING"));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        StockReversalPolicy.checkOriginal(
                                new StockReversalPolicy.Original(1, 2, false, "LOSS")));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        StockReversalPolicy.checkOriginal(
                                new StockReversalPolicy.Original(1, 1, false, "ISSUE")));
        assertThrows(IllegalArgumentException.class, () -> StockReversalPolicy.checkFlowCount(2));
    }

    @Test
    public void preserveCostPrecisionAndHalfUp() {
        assertEquals(valueOf(101, 2), StockCostPolicy.calculate(ONE, valueOf(1005, 3)));
        assertThrows(
                IllegalArgumentException.class,
                () -> StockCostPolicy.calculate(ONE, valueOf(1, 7)));
    }
}
