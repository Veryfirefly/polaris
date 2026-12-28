package com.xsdq.polaris.console.controller.procurement;

import com.xsdq.polaris.application.procurement.dto.PurchaseDashboardDTO;
import com.xsdq.polaris.application.procurement.service.query.PurchaseQueryAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/procurement")
public class PurchaseQueryController {
    private final PurchaseQueryAppService service;

    public PurchaseQueryController(PurchaseQueryAppService service) {
        this.service = service;
    }

    @AuditOperation
    @GetMapping
    public Response<PurchaseDashboardDTO> read() {
        return Response.ok(service.dashboard());
    }
}
