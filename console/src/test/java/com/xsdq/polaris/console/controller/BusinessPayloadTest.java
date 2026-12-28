package com.xsdq.polaris.console.controller;

import static org.junit.Assert.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xsdq.polaris.application.inventory.dto.InventoryDashboardDTO;
import com.xsdq.polaris.application.procurement.command.order.CreatePurchaseOrderCommand;
import com.xsdq.polaris.application.procurement.command.receipt.ReceivePurchaseCommand;
import com.xsdq.polaris.application.procurement.dto.PurchaseDashboardDTO;
import com.xsdq.polaris.application.product.command.product.SaveProductCommand;
import com.xsdq.polaris.application.product.dto.product.ProductOverviewDTO;

import org.junit.Test;

import java.util.List;

public class BusinessPayloadTest {
    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules();

    @Test
    public void productRequestKeepsUnitsBarcodesAndProfileDetails() throws Exception {
        var input =
                json.readValue(
                        """
                {
                  "family":{"id":3,"name":"插座","categoryId":2,"brandId":1,"version":4},
                  "items":[{"id":5,"spuId":3,"units":[
                    {"name":"盒","factor":10,"price":99,"barcodes":["000123"]}]}],
                  "profile":{"model":"GN-B9220","fields":[{"key":"color","variant":true}],
                    "common":{},"details":[{"id":5,"model":"W","values":{"color":["white"]}}]},
                  "confirmed":true
                }
                """,
                        SaveProductCommand.class);
        assertEquals(Long.valueOf(3), input.family().id());
        assertEquals(List.of("000123"), input.items().getFirst().units().getFirst().barcodes());
        assertEquals(List.of("white"), input.profile().details().getFirst().values().get("color"));
        assertTrue(input.confirmed());
    }

    @Test
    public void ordersAndReceiptsKeepTheSameLineAndAllocationFormat() throws Exception {
        var payload =
                """
                {"code":"PO-1","supplierId":1,"channelId":2,"orderId":null,"fee":2,"orderFee":1,
                 "lines":[{"skuId":3,"unit":"盒","qty":1,"price":10,"actual":9,
                 "warrantyStart":"2026-12-01","distribution":{"41":2},"distributionReason":"复核"}]}
                """;
        var order = json.readValue(payload, CreatePurchaseOrderCommand.class);
        var receipt = json.readValue(payload, ReceivePurchaseCommand.class);
        assertEquals(order.lines(), receipt.lines());
        var line = receipt.lines().getFirst();
        assertEquals("2026-12-01", line.warrantyStart().toString());
        assertEquals(2, line.distribution().get(41L).intValueExact());
        assertEquals(9, line.actual().intValueExact());
    }

    @Test
    public void overviewResponsesRetainTheirTopLevelFields() throws Exception {
        assertRoundTrip(
                ProductOverviewDTO.class,
                """
                {"categories":[],"brands":[],"families":[],"items":[],
                 "attributes":[],"templates":[],"profiles":{},"usage":[]}
                """);
        assertRoundTrip(
                InventoryDashboardDTO.class,
                """
                {"levels":[],"batches":[],"rolls":[],"flows":[],"reservations":[],"counts":[],
                 "defects":[],"defectSummary":[],"notices":[],"allocations":[],"losses":[]}
                """);
        assertRoundTrip(
                PurchaseDashboardDTO.class,
                """
                {"suppliers":[],"channels":[],"orders":[],"lines":[],"receipts":[],"batches":[],
                 "returns":[],"payments":[],"adjustments":[],"demands":[]}
                """);
    }

    private void assertRoundTrip(Class<?> type, String payload) throws Exception {
        var result = json.readValue(payload, type);
        assertEquals(json.readTree(payload), json.valueToTree(result));
    }
}
