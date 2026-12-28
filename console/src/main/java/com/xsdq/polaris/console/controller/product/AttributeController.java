package com.xsdq.polaris.console.controller.product;

import com.xsdq.polaris.application.product.command.attribute.SaveAttributeCommand;
import com.xsdq.polaris.application.product.service.attribute.AttributeAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
public class AttributeController {
    private final AttributeAppService attributes;

    public AttributeController(AttributeAppService attributes) {
        this.attributes = attributes;
    }

    @AuditOperation
    @PostMapping("/attributes")
    public Response<String> define(@RequestBody SaveAttributeCommand body) {
        return Response.ok(attributes.define(body));
    }
}
