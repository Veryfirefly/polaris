package com.xsdq.polaris.console.controller.procurement;

import com.xsdq.polaris.application.procurement.command.order.ClosePurchaseOrderCommand;
import com.xsdq.polaris.application.procurement.command.order.CreatePurchaseOrderCommand;
import com.xsdq.polaris.application.procurement.service.order.PurchaseOrderAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/procurement")
public class PurchaseOrderController {
    private final PurchaseOrderAppService service;

    public PurchaseOrderController(PurchaseOrderAppService service) {
        this.service = service;
    }

    @AuditOperation
    @PostMapping("/orders")
    public Response<Long> order(@RequestBody CreatePurchaseOrderCommand cmd) {
        return Response.ok(service.order(cmd));
    }

    @AuditOperation
    @PostMapping("/orders/{id}/close")
    public Response<Void> close(@PathVariable long id, @RequestBody ClosePurchaseOrderCommand cmd) {
        service.close(id, cmd);
        return Response.ok();
    }
}
