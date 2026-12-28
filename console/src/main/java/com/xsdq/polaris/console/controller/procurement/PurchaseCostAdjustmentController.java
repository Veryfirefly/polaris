package com.xsdq.polaris.console.controller.procurement;

import com.xsdq.polaris.application.procurement.command.AdjustPurchaseCostCommand;
import com.xsdq.polaris.application.procurement.service.adjustment.PurchaseCostAdjustmentAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/procurement")
public class PurchaseCostAdjustmentController {
    private final PurchaseCostAdjustmentAppService service;

    public PurchaseCostAdjustmentController(PurchaseCostAdjustmentAppService service) {
        this.service = service;
    }

    @AuditOperation
    @PostMapping("/adjustments")
    public Response<Void> adjust(@RequestBody AdjustPurchaseCostCommand cmd) {
        service.adjust(cmd);
        return Response.ok();
    }
}
