package com.xsdq.polaris.console.controller.product;

import com.xsdq.polaris.application.product.command.attribute.SaveCategoryTemplateCommand;
import com.xsdq.polaris.application.product.service.template.CategoryTemplateAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
public class CategoryTemplateController {
    private final CategoryTemplateAppService templates;

    public CategoryTemplateController(CategoryTemplateAppService templates) {
        this.templates = templates;
    }

    @AuditOperation
    @PostMapping("/templates")
    public Response<Long> configure(@RequestBody SaveCategoryTemplateCommand body) {
        return Response.ok(templates.configure(body));
    }
}
