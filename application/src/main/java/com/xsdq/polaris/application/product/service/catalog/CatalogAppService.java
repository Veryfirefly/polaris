package com.xsdq.polaris.application.product.service.catalog;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.product.command.catalog.SaveBrandCommand;
import com.xsdq.polaris.application.product.command.catalog.SaveCategoryCommand;
import com.xsdq.polaris.application.product.dto.catalog.CatalogDTO;
import com.xsdq.polaris.application.product.port.CatalogReader;
import com.xsdq.polaris.application.product.query.ProductLabelQuery;
import com.xsdq.polaris.application.transaction.*;
import com.xsdq.polaris.domain.product.repository.CatalogRepository;

import java.util.*;

public class CatalogAppService {
    private final CatalogRepository repository;
    private final CatalogReader queries;

    public CatalogAppService(CatalogRepository repository, CatalogReader queries) {
        this.repository = repository;
        this.queries = queries;
    }

    @ReadTransaction
    public CatalogDTO read() {
        return queries.read();
    }

    @ReadTransaction
    public String label(ProductLabelQuery query) {
        return queries.label(query.id(), query.qr(), query.type());
    }

    @WriteTransaction
    public long saveCategory(SaveCategoryCommand input) {
        return saveReference(
                new CatalogRepository.Reference(
                        false, input.id(), input.name(), input.parentId(), input.enabled()));
    }

    @WriteTransaction
    public long saveBrand(SaveBrandCommand input) {
        return saveReference(
                new CatalogRepository.Reference(
                        true, input.id(), input.name(), input.parentId(), input.enabled()));
    }

    private long saveReference(CatalogRepository.Reference ref) {
        if (ref.parentId() != null)
            require(repository.validReference(false, ref.parentId()), "上级分类无效");
        long id = repository.saveReference(ref);
        AuditFacts.change(id, Map.of(), Map.of("name", ref.name(), "enabled", ref.enabled()));
        return id;
    }
}
