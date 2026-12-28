package com.xsdq.polaris.application.product.service.template;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.product.assembler.CategoryTemplateAssembler;
import com.xsdq.polaris.application.product.command.attribute.SaveCategoryTemplateCommand;
import com.xsdq.polaris.application.product.service.access.CatalogAccess;
import com.xsdq.polaris.application.product.service.attribute.AttributeLibrary;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.domain.product.repository.CatalogRepository;
import com.xsdq.polaris.domain.product.repository.ProfileRepository;

import java.util.Map;

public class CategoryTemplateAppService {
    private final CatalogRepository catalog;
    private final ProfileRepository profiles;
    private final AttributeLibrary library;
    private final CatalogAccess permissions;

    public CategoryTemplateAppService(
            CatalogRepository catalog,
            ProfileRepository profiles,
            AttributeLibrary library,
            CatalogAccess permissions) {
        this.catalog = catalog;
        this.profiles = profiles;
        this.library = library;
        this.permissions = permissions;
    }

    @WriteTransaction
    public long configure(SaveCategoryTemplateCommand input) {
        permissions.check("template");
        profiles.lockCatalog();
        var next = CategoryTemplateAssembler.toDomain(input);
        require(catalog.validReference(false, next.categoryId()), "分类不可用");
        var old = profiles.templates().get(next.categoryId());
        next.validate(library.definitions(), old == null ? null : old.value());
        profiles.save(next, input.version());
        AuditFacts.change(
                next.categoryId(),
                old == null ? Map.of() : Map.of("fields", old.value().fields()),
                Map.of("fields", next.fields()));
        return next.categoryId();
    }
}
