package com.xsdq.polaris.console.controller.product;

import com.xsdq.polaris.application.product.command.product.CorrectSpecificationCommand;
import com.xsdq.polaris.application.product.service.correction.SpecificationCorrectionAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
public class SpecificationCorrectionController {
    private final SpecificationCorrectionAppService corrections;

    public SpecificationCorrectionController(SpecificationCorrectionAppService corrections) {
        this.corrections = corrections;
    }

    @AuditOperation
    @PostMapping("/corrections")
    public Response<Long> correct(@RequestBody CorrectSpecificationCommand body) {
        return Response.ok(corrections.correct(body));
    }
}
