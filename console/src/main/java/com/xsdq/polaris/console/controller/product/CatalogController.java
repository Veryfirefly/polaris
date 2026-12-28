package com.xsdq.polaris.console.controller.product;

import com.xsdq.polaris.application.product.command.catalog.SaveBrandCommand;
import com.xsdq.polaris.application.product.command.catalog.SaveCategoryCommand;
import com.xsdq.polaris.application.product.query.ProductLabelQuery;
import com.xsdq.polaris.application.product.service.catalog.CatalogAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
public class CatalogController {
    private final CatalogAppService service;

    public CatalogController(CatalogAppService service) {
        this.service = service;
    }

    @AuditOperation
    @PostMapping("/categories")
    public Response<Long> category(@RequestBody SaveCategoryCommand input) {
        return Response.ok(service.saveCategory(input));
    }

    @AuditOperation
    @PostMapping("/brands")
    public Response<Long> brand(@RequestBody SaveBrandCommand input) {
        return Response.ok(service.saveBrand(input));
    }

    @GetMapping("/labels/{id}")
    public Response<String> label(
            @PathVariable long id,
            @RequestParam(defaultValue = "false") boolean qr,
            @RequestParam(defaultValue = "sku") String type) {
        return Response.ok(service.label(new ProductLabelQuery(id, qr, type)));
    }
}
