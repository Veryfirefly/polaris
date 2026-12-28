package com.xsdq.polaris.console.controller.procurement;

import com.xsdq.polaris.application.procurement.command.PurchaseReturnCommand;
import com.xsdq.polaris.application.procurement.command.settlement.SettlePurchaseReturnCommand;
import com.xsdq.polaris.application.procurement.service.returns.PurchaseReturnAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/procurement")
public class PurchaseReturnController {
    private final PurchaseReturnAppService service;

    public PurchaseReturnController(PurchaseReturnAppService service) {
        this.service = service;
    }

    @AuditOperation
    @PostMapping("/returns")
    public Response<Void> returned(@RequestBody PurchaseReturnCommand cmd) {
        service.returned(cmd);
        return Response.ok();
    }

    @AuditOperation
    @PostMapping("/settlements")
    public Response<Void> settle(@RequestBody SettlePurchaseReturnCommand cmd) {
        service.settle(cmd);
        return Response.ok();
    }
}
