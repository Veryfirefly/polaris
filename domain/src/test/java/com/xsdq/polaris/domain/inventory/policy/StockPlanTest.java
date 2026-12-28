package com.xsdq.polaris.domain.inventory.policy;

import static org.junit.Assert.*;

import static java.math.BigDecimal.*;

import com.xsdq.polaris.domain.inventory.model.batch.Batch;
import com.xsdq.polaris.domain.inventory.model.batch.BatchId;
import com.xsdq.polaris.domain.inventory.repository.StockRepository;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class StockPlanTest {
    @Test
    public void arrivalKeepsOriginalAndFinalAllocationIndependent() {
        var suggestion = new LinkedHashMap<>(Map.of(1L, valueOf(8)));
        var selected = new LinkedHashMap<>(Map.of(1L, valueOf(4), 2L, valueOf(4)));
        var plan = new StockPlan.Arrival(suggestion, selected);
        suggestion.clear();
        selected.clear();
        assertTrue(plan.adjusted());
        assertEquals(Map.of(1L, valueOf(8)), plan.suggested());
        assertEquals(Map.of(1L, valueOf(4), 2L, valueOf(4)), plan.assigned());
        assertThrows(UnsupportedOperationException.class, () -> plan.assigned().clear());
        assertFalse(
                new StockPlan.Arrival(plan.suggested(), Map.of(1L, valueOf(800, 2))).adjusted());
    }

    Batch batch(long id, long qty) {
        return new Batch(
                new BatchId(id),
                new SkuId(1),
                valueOf(qty),
                valueOf(qty),
                valueOf(qty),
                valueOf(qty),
                ZERO);
    }

    @Test
    public void fifoAndHolds() {
        var batches = List.of(batch(1, 60), batch(2, 40));
        var plan = StockPlan.issue(batches, null, valueOf(75), valueOf(25));
        assertEquals(valueOf(-60), plan.getFirst().quantity());
        assertEquals(valueOf(-15), plan.getLast().quantity());
        assertThrows(
                IllegalArgumentException.class,
                () -> StockPlan.issue(batches, null, valueOf(76), valueOf(25)));
    }

    @Test
    public void noJoiningAndBestFit() {
        var rolls =
                List.of(
                        new StockRepository.Material(1, 1, valueOf(8), valueOf(2)),
                        new StockRepository.Material(2, 2, valueOf(4), ZERO));
        assertNull(StockPlan.select(rolls, null, null, valueOf(9)));
        assertEquals(2, StockPlan.select(rolls, null, null, valueOf(3)).id());
    }
}
