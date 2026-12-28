package com.xsdq.polaris.console.controller.inventory;

import com.xsdq.polaris.application.inventory.service.issue.StockIssueAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory")
public class StockIssueController {
    private final StockIssueAppService service;

    public StockIssueController(StockIssueAppService service) {
        this.service = service;
    }

    @AuditOperation
    @PostMapping("/issues")
    public Response<Void> issue(@RequestBody StockOperationRequest cmd) {
        service.issue(cmd.toIssueStockCommand());
        return Response.ok();
    }
}
