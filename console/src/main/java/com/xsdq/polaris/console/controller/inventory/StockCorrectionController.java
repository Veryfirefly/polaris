package com.xsdq.polaris.console.controller.inventory;

import com.xsdq.polaris.application.inventory.service.correction.StockCorrectionAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory")
public class StockCorrectionController {
    private final StockCorrectionAppService service;

    public StockCorrectionController(StockCorrectionAppService service) {
        this.service = service;
    }

    @AuditOperation
    @PostMapping("/corrections")
    public Response<Void> correct(@RequestBody StockOperationRequest cmd) {
        service.correct(cmd.toCorrectStockCommand());
        return Response.ok();
    }

    @AuditOperation
    @PostMapping("/reversals")
    public Response<Void> reverse(@RequestBody StockOperationRequest cmd) {
        service.reverse(cmd.toReverseStockCommand());
        return Response.ok();
    }
}
