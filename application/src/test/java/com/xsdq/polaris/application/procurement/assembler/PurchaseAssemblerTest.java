package com.xsdq.polaris.application.procurement.assembler;

import static org.junit.Assert.*;

import static java.math.BigDecimal.*;

import com.xsdq.polaris.application.procurement.dto.PendingOrderLineDTO;
import com.xsdq.polaris.application.procurement.dto.PurchaseLineDTO;
import com.xsdq.polaris.domain.procurement.model.order.PurchaseOrder;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.List;

public class PurchaseAssemblerTest {
    @Test
    public void directPurchaseUsesQuotedPriceAndSelectedUnit() {
        var input =
                new PurchaseLineDTO(
                        null, 2, "件", ONE, TEN, null, null, null, null, null, null, null);
        var line = PurchaseAssembler.toLine(new SkuId(2), input, input.unit(), ONE);
        assertEquals("件", line.unit());
        assertEquals(TEN, line.price());
        assertEquals(ONE, line.factor());
    }

    @Test
    public void receiptUsesOrderedPriceAndActualQuantityWithBothFees() {
        var pending = new PendingOrderLineDTO(3, 2, "盒", TEN, new BigDecimal("20"), ONE, ZERO);
        var input =
                new PurchaseLineDTO(
                        3L,
                        2,
                        "件",
                        ONE,
                        TEN,
                        new BigDecimal("9"),
                        ONE,
                        null,
                        null,
                        null,
                        null,
                        null);
        var line = PurchaseAssembler.toLine(new SkuId(2), input, pending);
        assertEquals("盒", line.unit());
        assertEquals(TEN, line.factor());
        var lines = List.of(line);
        var order = PurchaseOrder.create("PO-1", 1, 2, lines, ONE);
        var receipt =
                PurchaseAssembler.toReceipt(order, lines, List.of(input), new BigDecimal("2"));
        var entry = receipt.entries().getFirst();
        assertEquals(pending.price(), entry.line().price());
        assertEquals(input.actual(), entry.actual());
        assertEquals(new BigDecimal("23.00"), entry.cost());
    }
}
