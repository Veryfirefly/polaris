package com.xsdq.polaris.infrastructure.config;

import com.xsdq.polaris.application.product.port.CatalogReader;
import com.xsdq.polaris.application.product.port.ProductAccess;
import com.xsdq.polaris.application.product.port.SkuUsageReader;
import com.xsdq.polaris.application.product.service.access.CatalogAccess;
import com.xsdq.polaris.application.product.service.attribute.AttributeAppService;
import com.xsdq.polaris.application.product.service.attribute.AttributeLibrary;
import com.xsdq.polaris.application.product.service.catalog.CatalogAppService;
import com.xsdq.polaris.application.product.service.correction.SpecificationCorrectionAppService;
import com.xsdq.polaris.application.product.service.profile.CatalogWriter;
import com.xsdq.polaris.application.product.service.profile.ProductAppService;
import com.xsdq.polaris.application.product.service.query.ProductQueryAppService;
import com.xsdq.polaris.application.product.service.template.CategoryTemplateAppService;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.domain.product.repository.CatalogRepository;
import com.xsdq.polaris.domain.product.repository.ProfileRepository;

import org.springframework.context.annotation.*;
import org.springframework.security.core.context.SecurityContextHolder;

@Configuration
public class CatalogConfiguration {
    @Bean
    public CatalogAppService catalogService(CatalogRepository catalog, CatalogReader queries) {
        return new CatalogAppService(catalog, queries);
    }

    @Bean
    public CatalogAccess catalogAccess() {
        ProductAccess access =
                code -> {
                    var auth = SecurityContextHolder.getContext().getAuthentication();
                    return auth != null
                            && auth.getAuthorities().stream()
                                    .anyMatch(a -> code.equals(a.getAuthority()));
                };
        return new CatalogAccess(access);
    }

    @Bean
    public CatalogWriter catalogWriter(
            CatalogRepository catalog, SkuUsageReader constraints, OperatorContext operator) {
        return new CatalogWriter(catalog, constraints, operator);
    }

    @Bean
    public ProductQueryAppService productQueryService(
            CatalogReader queries, ProfileRepository profiles, SkuUsageReader constraints) {
        return new ProductQueryAppService(queries, profiles, constraints);
    }

    @Bean
    public AttributeLibrary attributeLibrary(ProfileRepository profiles) {
        return new AttributeLibrary(profiles);
    }

    @Bean
    public AttributeAppService attributeService(
            ProfileRepository profiles, AttributeLibrary library, CatalogAccess permissions) {
        return new AttributeAppService(profiles, library, permissions);
    }

    @Bean
    public CategoryTemplateAppService categoryTemplateService(
            CatalogRepository catalog,
            ProfileRepository profiles,
            AttributeLibrary library,
            CatalogAccess permissions) {
        return new CategoryTemplateAppService(catalog, profiles, library, permissions);
    }

    @Bean
    public SpecificationCorrectionAppService specificationCorrectionService(
            CatalogRepository catalog,
            ProfileRepository profiles,
            SkuUsageReader constraints,
            AttributeLibrary library,
            CatalogAccess permissions,
            OperatorContext operator) {
        return new SpecificationCorrectionAppService(
                catalog, profiles, constraints, library, permissions, operator);
    }

    @Bean
    public ProductAppService productService(
            CatalogRepository catalog,
            ProfileRepository profiles,
            SkuUsageReader constraints,
            AttributeLibrary library,
            CatalogAccess permissions,
            CatalogWriter writer) {
        return new ProductAppService(catalog, profiles, constraints, library, permissions, writer);
    }
}
