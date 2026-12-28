package com.xsdq.polaris.console.controller.procurement;

import com.xsdq.polaris.application.procurement.command.SavePurchasePartnerCommand;
import com.xsdq.polaris.application.procurement.service.partner.PurchasePartnerAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/procurement")
public class PurchasePartnerController {
    private final PurchasePartnerAppService service;

    public PurchasePartnerController(PurchasePartnerAppService service) {
        this.service = service;
    }

    @AuditOperation(mask = {"phone"})
    @PostMapping("/suppliers")
    public Response<Long> supplier(@RequestBody SavePurchasePartnerCommand p) {
        return Response.ok(service.saveSupplier(p));
    }

    @AuditOperation
    @PostMapping("/channels")
    public Response<Long> channel(@RequestBody SavePurchasePartnerCommand p) {
        return Response.ok(service.saveChannel(p));
    }
}
