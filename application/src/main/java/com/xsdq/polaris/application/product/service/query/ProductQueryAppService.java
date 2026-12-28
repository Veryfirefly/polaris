package com.xsdq.polaris.application.product.service.query;

import com.xsdq.polaris.application.product.assembler.CategoryTemplateAssembler;
import com.xsdq.polaris.application.product.assembler.ProductAssembler;
import com.xsdq.polaris.application.product.assembler.ProductAttributeAssembler;
import com.xsdq.polaris.application.product.dto.product.ProductOverviewDTO;
import com.xsdq.polaris.application.product.dto.product.ProductProfileDTO;
import com.xsdq.polaris.application.product.port.CatalogReader;
import com.xsdq.polaris.application.product.port.SkuUsageReader;
import com.xsdq.polaris.application.transaction.ReadTransaction;
import com.xsdq.polaris.domain.product.repository.ProfileRepository;

import java.util.HashMap;

public class ProductQueryAppService {
    private final CatalogReader queries;
    private final ProfileRepository profiles;
    private final SkuUsageReader constraints;

    public ProductQueryAppService(
            CatalogReader queries, ProfileRepository profiles, SkuUsageReader constraints) {
        this.queries = queries;
        this.profiles = profiles;
        this.constraints = constraints;
    }

    @ReadTransaction
    public ProductOverviewDTO read() {
        var data = queries.read();
        var library =
                profiles.attributes().values().stream()
                        .map(r -> ProductAttributeAssembler.toDTO(r.value(), r.version()))
                        .toList();
        var sheets = new HashMap<Long, ProductProfileDTO>();
        profiles.profiles().forEach((id, p) -> sheets.put(id, ProductAssembler.toProfileDTO(p)));
        return new ProductOverviewDTO(
                data.categories(),
                data.brands(),
                data.families(),
                data.items(),
                library,
                profiles.templates().values().stream()
                        .map(CategoryTemplateAssembler::toDTO)
                        .toList(),
                sheets,
                constraints.usage(null));
    }
}
