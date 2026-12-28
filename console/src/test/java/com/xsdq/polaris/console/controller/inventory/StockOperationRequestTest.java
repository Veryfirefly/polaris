package com.xsdq.polaris.console.controller.inventory;

import static org.junit.Assert.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xsdq.polaris.application.inventory.command.defect.ReportDefectCommand;
import com.xsdq.polaris.application.inventory.command.defect.ResolveDefectCommand;
import com.xsdq.polaris.application.inventory.command.reservation.AllocateArrivalCommand;
import com.xsdq.polaris.application.inventory.command.reservation.ReleaseReservationCommand;
import com.xsdq.polaris.application.inventory.command.reservation.ReserveStockCommand;
import com.xsdq.polaris.application.inventory.command.stock.CorrectStockCommand;
import com.xsdq.polaris.application.inventory.command.stock.IssueStockCommand;
import com.xsdq.polaris.application.inventory.command.stock.ReverseStockCommand;

import org.junit.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class StockOperationRequestTest {
    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules();

    @Test
    public void legacyRequestMapsToEightDistinctCommands() throws Exception {
        var request =
                json.readValue(
                        """
                {
                  "code":"INV1","skuId":1,"batchId":2,"materialId":3,"qty":1.5,
                  "referenceNo":"R1","reason":"复核","reservationId":4,"businessType":"REPAIR",
                  "neededAt":"2026-11-01T10:00:00","expiresAt":"2026-11-02T12:00:00",
                  "paid":true,"cancel":true,"orderLineId":5,"unitCost":4.25,
                  "supplierId":6,"action":"LOSS","flowId":7
                }
                """,
                        StockOperationRequest.class);
        var qty = new BigDecimal("1.5");
        var cost = new BigDecimal("4.25");
        var needed = LocalDateTime.of(2026, 11, 1, 10, 0);
        var expires = LocalDateTime.of(2026, 11, 2, 12, 0);
        assertEquals(
                new IssueStockCommand("INV1", 1, 2L, 3L, qty, "R1", "复核", 4L),
                request.toIssueStockCommand());
        assertEquals(
                new ReserveStockCommand(
                        "INV1", 1, 2L, 3L, qty, "R1", "复核", "REPAIR", needed, expires, true),
                request.toReserveStockCommand());
        assertEquals(
                new ReleaseReservationCommand("INV1", 1, qty, "复核", 4L, expires, true),
                request.toReleaseReservationCommand());
        assertEquals(
                new AllocateArrivalCommand("INV1", 1, qty, "复核", 4L, 5L),
                request.toAllocateArrivalCommand());
        assertEquals(
                new ReportDefectCommand("INV1", 1, 2L, 3L, qty, "R1", "复核", cost, 6L, "LOSS"),
                request.toReportDefectCommand());
        assertEquals(
                new ResolveDefectCommand("INV1", 1, "复核", cost, 6L, "LOSS"),
                request.toResolveDefectCommand());
        assertEquals(
                new CorrectStockCommand("INV1", 1, 2L, 3L, qty, "复核", cost, "LOSS"),
                request.toCorrectStockCommand());
        assertEquals(new ReverseStockCommand("INV1", 1, "复核", 7L), request.toReverseStockCommand());
    }

    @Test
    public void missingOptionalFieldsRetainTheirOriginalDefaults() throws Exception {
        var request =
                json.readValue(
                        """
                {"skuId":1,"code":"INV1","reservationId":4,"qty":2}
                """,
                        StockOperationRequest.class);
        assertEquals(
                new ReleaseReservationCommand(
                        "INV1", 1, new BigDecimal("2"), null, 4L, null, false),
                request.toReleaseReservationCommand());
    }
}
