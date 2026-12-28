package com.xsdq.polaris.application.product.assembler;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import com.xsdq.polaris.application.product.command.attribute.SaveCategoryTemplateCommand;
import com.xsdq.polaris.application.product.dto.attribute.CategoryTemplateDTO;
import com.xsdq.polaris.domain.product.model.category.CategoryTemplate;
import com.xsdq.polaris.domain.product.repository.ProfileRepository.Revision;

public final class CategoryTemplateAssembler {
    private CategoryTemplateAssembler() {}

    public static CategoryTemplate toDomain(SaveCategoryTemplateCommand input) {
        require(input.fields() != null, "缺少模板配置");
        return new CategoryTemplate(
                input.categoryId(),
                input.fields().stream()
                        .map(
                                r ->
                                        new CategoryTemplate.Entry(
                                                r.key(), r.variant(), r.hidden(), r.inherited()))
                        .toList());
    }

    public static CategoryTemplateDTO toDTO(Revision<CategoryTemplate> revision) {
        var template = revision.value();
        return new CategoryTemplateDTO(
                template.categoryId(),
                template.fields().stream()
                        .map(
                                e ->
                                        new CategoryTemplateDTO.Rule(
                                                e.key(), e.variant(), e.hidden(), e.inherited()))
                        .toList(),
                revision.version());
    }
}
