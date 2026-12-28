package com.xsdq.polaris.domain.inventory.model.defect;

import static org.junit.Assert.*;

import static java.math.BigDecimal.*;

import org.junit.Test;

public class DefectTest {
    @Test
    public void countOnlyStoredDefectsAtProportionalCost() {
        var defect = new Defect(1, 2, null, null, TWO, valueOf(101, 2), "STORE");
        assertEquals(valueOf(51, 2), defect.reconcileCount(ONE).cost());
        assertEquals("LOSS", defect.reconcileCount(ZERO).state());
        assertThrows(
                IllegalArgumentException.class, () -> defect.resolve("REPAIR").reconcileCount(ONE));
    }
}
