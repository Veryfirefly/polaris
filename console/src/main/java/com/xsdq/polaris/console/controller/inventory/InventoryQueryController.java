package com.xsdq.polaris.console.controller.inventory;

import com.xsdq.polaris.application.inventory.dto.InventoryDashboardDTO;
import com.xsdq.polaris.application.inventory.service.query.InventoryQueryAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory")
public class InventoryQueryController {
    private final InventoryQueryAppService service;

    public InventoryQueryController(InventoryQueryAppService service) {
        this.service = service;
    }

    @GetMapping
    public Response<InventoryDashboardDTO> read() {
        return Response.ok(service.dashboard(false));
    }

    @AuditOperation
    @GetMapping("/costs")
    public Response<InventoryDashboardDTO> costs() {
        return Response.ok(service.dashboard(true));
    }
}
