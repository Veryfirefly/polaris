package com.xsdq.polaris.domain.inventory.model.reservation;

import static org.junit.Assert.*;

import static java.math.BigDecimal.*;

import org.junit.Test;

public class ReservationTest {
    private Reservation hold(Long batch) {
        return Reservation.create(
                "R1", "REPAIR", "W1", 1, batch, null, TEN, valueOf(6), null, null, false, 7);
    }

    @Test
    public void splitConservesDemandAndKeepsHistoryOnOriginalBatch() {
        var before = hold(11L).consume(ONE, "W1").release(TWO);
        var arrival = before.replenish(12, null, valueOf(3));
        var original = arrival.original();
        var extra = arrival.additional();
        assertEquals(Long.valueOf(11), original.batchId());
        assertEquals(Long.valueOf(12), extra.batchId());
        assertEquals(before.requested(), original.requested().add(extra.requested()));
        assertEquals(before.held(), original.held());
        assertEquals(ONE, original.used());
        assertEquals(TWO, original.released());
        assertEquals(ONE, original.shortage());
        assertEquals(valueOf(3), extra.held());
        assertEquals(ZERO, extra.shortage());
        assertEquals("W1", extra.referenceNo());
        assertNotEquals(original.code(), extra.code());
    }

    @Test
    public void floatingHoldsStayUnboundAndEndedHoldsRejectChanges() {
        var held = hold(null);
        var arrival = held.replenish(1, null, valueOf(4));
        assertNull(arrival.additional());
        assertNull(arrival.original().batchId());
        var ended = arrival.original().consume(TEN, "W1");
        assertEquals("FULFILLED", ended.state());
        assertThrows(IllegalArgumentException.class, () -> ended.release(ONE));
        assertThrows(IllegalArgumentException.class, () -> held.consume(ONE, "OTHER"));
        assertThrows(IllegalArgumentException.class, () -> held.release(TEN));
        assertThrows(IllegalArgumentException.class, () -> held.replenish(1, null, TEN));
        assertEquals(valueOf(5), held.convertToShortage(ONE).shortage());
        assertEquals(
                Long.valueOf(2),
                hold(1L).convertToShortage(valueOf(6))
                        .replenish(2, null, TEN)
                        .original()
                        .batchId());
    }
}
