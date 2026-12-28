package com.xsdq.polaris.console.controller.inventory;

import com.xsdq.polaris.application.inventory.service.reservation.ReservationAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory")
public class ReservationController {
    private final ReservationAppService holds;

    public ReservationController(ReservationAppService holds) {
        this.holds = holds;
    }

    @AuditOperation
    @PostMapping("/reservations")
    public Response<Void> reserve(@RequestBody StockOperationRequest cmd) {
        holds.reserve(cmd.toReserveStockCommand());
        return Response.ok();
    }

    @AuditOperation
    @PostMapping("/releases")
    public Response<Void> release(@RequestBody StockOperationRequest cmd) {
        holds.release(cmd.toReleaseReservationCommand());
        return Response.ok();
    }
}
