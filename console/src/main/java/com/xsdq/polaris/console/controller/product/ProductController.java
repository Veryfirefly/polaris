package com.xsdq.polaris.console.controller.product;

import com.xsdq.polaris.application.product.command.product.SaveProductCommand;
import com.xsdq.polaris.application.product.service.profile.ProductAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductAppService products;

    public ProductController(ProductAppService products) {
        this.products = products;
    }

    @AuditOperation
    @PostMapping("/spu")
    public Response<Long> family(@RequestBody SaveProductCommand input) {
        return Response.ok(products.save(input));
    }

    @AuditOperation
    @PostMapping("/sku")
    public Response<Long> sku(@RequestBody SaveProductCommand input) {
        return Response.ok(products.save(input));
    }

    @AuditOperation
    @PostMapping("/price")
    public Response<Long> price(@RequestBody SaveProductCommand input) {
        return Response.ok(products.save(input));
    }
}
