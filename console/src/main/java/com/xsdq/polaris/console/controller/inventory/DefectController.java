package com.xsdq.polaris.console.controller.inventory;

import com.xsdq.polaris.application.inventory.service.defect.DefectAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory")
public class DefectController {
    private final DefectAppService service;

    public DefectController(DefectAppService service) {
        this.service = service;
    }

    @AuditOperation
    @PostMapping("/defects")
    public Response<Void> defect(@RequestBody StockOperationRequest cmd) {
        service.defect(cmd.toReportDefectCommand());
        return Response.ok();
    }

    @AuditOperation
    @PostMapping("/defects/{id}/resolve")
    public Response<Void> resolve(@PathVariable long id, @RequestBody StockOperationRequest cmd) {
        service.resolve(id, cmd.toResolveDefectCommand());
        return Response.ok();
    }
}
