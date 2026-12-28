package com.xsdq.polaris.console.controller.procurement;

import com.xsdq.polaris.application.procurement.command.receipt.ReceivePurchaseCommand;
import com.xsdq.polaris.application.procurement.command.receipt.ReverseReceiptCommand;
import com.xsdq.polaris.application.procurement.service.receipt.PurchaseReceiptAppService;
import com.xsdq.polaris.application.procurement.service.receipt.ReceiptReversalAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/procurement")
public class PurchaseReceiptController {
    private final PurchaseReceiptAppService service;
    private final ReceiptReversalAppService reversals;

    public PurchaseReceiptController(
            PurchaseReceiptAppService service, ReceiptReversalAppService reversals) {
        this.service = service;
        this.reversals = reversals;
    }

    @AuditOperation
    @PostMapping("/receipts")
    public Response<Long> receive(@RequestBody ReceivePurchaseCommand cmd) {
        return Response.ok(service.receive(cmd));
    }

    @AuditOperation
    @PostMapping("/receipts/{id}/reverse")
    public Response<Void> reverse(@PathVariable long id, @RequestBody ReverseReceiptCommand cmd) {
        reversals.reverse(id, cmd);
        return Response.ok();
    }
}
