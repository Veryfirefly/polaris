package com.xsdq.polaris.console.controller.inventory;

import com.xsdq.polaris.application.inventory.service.allocation.ArrivalAllocationAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory")
public class ArrivalAllocationController {
    private final ArrivalAllocationAppService service;

    public ArrivalAllocationController(ArrivalAllocationAppService service) {
        this.service = service;
    }

    @AuditOperation
    @PostMapping("/allocations")
    public Response<Void> allocate(@RequestBody StockOperationRequest cmd) {
        service.allocate(cmd.toAllocateArrivalCommand());
        return Response.ok();
    }
}
