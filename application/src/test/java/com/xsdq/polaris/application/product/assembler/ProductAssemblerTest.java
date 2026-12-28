package com.xsdq.polaris.application.product.assembler;

import static org.junit.Assert.*;

import com.xsdq.polaris.application.product.command.attribute.SaveCategoryTemplateCommand;
import com.xsdq.polaris.application.product.dto.attribute.AttributeDefinitionDTO;
import com.xsdq.polaris.application.product.dto.attribute.CategoryTemplateDTO;
import com.xsdq.polaris.application.product.dto.product.ProductProfileDTO;
import com.xsdq.polaris.application.product.dto.product.SpecificationDetailDTO;
import com.xsdq.polaris.domain.product.repository.ProfileRepository.Revision;

import org.junit.Test;

import java.util.List;
import java.util.Map;

public class ProductAssemblerTest {
    @Test
    public void profilePreservesOptionIdsCustomAttributesAndSkuOverrides() {
        var color =
                new AttributeDefinitionDTO(
                        "color",
                        "颜色",
                        "SINGLE",
                        "",
                        0,
                        null,
                        null,
                        List.of(new AttributeDefinitionDTO.Option("white", "白色", true)),
                        true,
                        0);
        var profile =
                new ProductProfileDTO(
                        "GN-B9220",
                        List.of(
                                new ProductProfileDTO.Field("color", true, color),
                                new ProductProfileDTO.Field("holes", false, null)),
                        Map.of("holes", List.of("5")),
                        List.of(
                                new SpecificationDetailDTO(
                                        18L, "GN-B9220-W", Map.of("color", List.of("white")))));
        assertEquals(profile, ProductAssembler.toProfileDTO(ProductAssembler.toDomain(profile)));
    }

    @Test
    public void inheritedRuleRetainsNullUsageAndRevision() {
        var rules = List.of(new CategoryTemplateDTO.Rule("color", null, true, true));
        var command = new SaveCategoryTemplateCommand(12, rules, 7);
        var template = CategoryTemplateAssembler.toDomain(command);
        assertEquals(
                new CategoryTemplateDTO(12, rules, 7),
                CategoryTemplateAssembler.toDTO(new Revision<>(template, command.version())));
    }
}
