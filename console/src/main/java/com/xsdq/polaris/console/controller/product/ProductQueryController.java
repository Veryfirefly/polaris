package com.xsdq.polaris.console.controller.product;

import com.xsdq.polaris.application.product.dto.product.ProductOverviewDTO;
import com.xsdq.polaris.application.product.service.query.ProductQueryAppService;
import com.xsdq.polaris.common.response.Response;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
public class ProductQueryController {
    private final ProductQueryAppService products;

    public ProductQueryController(ProductQueryAppService products) {
        this.products = products;
    }

    @GetMapping
    public Response<ProductOverviewDTO> read() {
        return Response.ok(products.read());
    }

    @GetMapping("/categories")
    public Response<ProductOverviewDTO> categories() {
        return Response.ok(products.read());
    }

    @GetMapping("/brands")
    public Response<ProductOverviewDTO> brands() {
        return Response.ok(products.read());
    }
}
