package com.xsdq.polaris.domain.procurement.model.order;

import static com.xsdq.polaris.domain.procurement.model.order.PurchaseOrder.*;

import static org.junit.Assert.*;

import com.xsdq.polaris.domain.inventory.model.batch.Batch;
import com.xsdq.polaris.domain.procurement.model.receipt.Receipt;
import com.xsdq.polaris.domain.procurement.model.returns.PurchaseReturn;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.*;

public class PurchaseTest {
    @Test
    public void reverseReopensReceivedOrderAndRestoresFee() {
        var order =
                PurchaseOrder.create(
                        "PO",
                        1,
                        1,
                        List.of(new Line(new SkuId(1), "个", n("1"), n("10"), n("2"))),
                        n("5"));
        var received = order.receive(n("20"), true, null).order();
        var reversed = received.reverseReceipt(n("20"), n("5"));
        assertEquals("OPEN", reversed.state());
        assertEquals(0, reversed.allocated().signum());
        assertEquals(0, reversed.receivedAmount().signum());
        assertThrows(
                IllegalArgumentException.class, () -> reversed.reverseReceipt(n("20"), n("5")));
    }

    private BigDecimal n(String s) {
        return new BigDecimal(s);
    }

    @Test
    public void cumulativeRoundingAndPartialReceipts() {
        var lines =
                List.of(
                        new Line(new SkuId(1), "个", n("1"), n("10"), n("10")),
                        new Line(new SkuId(2), "个", n("1"), n("20"), n("10")));
        assertEquals(List.of(n("3.33"), n("6.67")), Receipt.allocate(lines, n("10")));
        var order = PurchaseOrder.create("P1", 1, 1, lines, n("10"));
        var first = order.receive(n("100"), false, null);
        assertThrows(IllegalArgumentException.class, () -> first.order().close(false));
        assertEquals(n("6.67"), first.order().receive(n("200"), true, null).share());
    }

    @Test
    public void lastUnitTakesTailAndHoldsAreProtected() {
        var batch = Batch.create(new SkuId(1), n("3"), n("10.00")).reserve(n("1"));
        assertThrows(IllegalArgumentException.class, () -> batch.issue(n("3")));
        assertEquals(n("-3.33"), batch.issue(n("1")).amount());
        assertEquals(
                n("0.00"), batch.reserve(n("-1")).issue(n("1")).next().issue(n("2")).next().cost());
    }

    @Test
    public void differencesRequireExplanation() {
        var r = new PurchaseReturn(n("10"), n("0"), false).settle(n("3"), "CREDIT", false, null);
        assertThrows(IllegalArgumentException.class, () -> r.settle(n("6"), "REFUND", true, null));
        assertTrue(r.settle(n("6"), "REFUND", true, "议价").closed());
    }
}
