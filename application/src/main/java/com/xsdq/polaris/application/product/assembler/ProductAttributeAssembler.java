package com.xsdq.polaris.application.product.assembler;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import com.xsdq.polaris.application.product.command.attribute.SaveAttributeCommand;
import com.xsdq.polaris.application.product.dto.attribute.AttributeDefinitionDTO;
import com.xsdq.polaris.domain.product.model.attribute.Attribute;

import java.util.List;

public final class ProductAttributeAssembler {
    private ProductAttributeAssembler() {}

    public static Attribute toDomain(SaveAttributeCommand input) {
        return toDomain(
                new AttributeDefinitionDTO(
                        input.key(),
                        input.name(),
                        input.type(),
                        input.unit(),
                        input.digits(),
                        input.min(),
                        input.max(),
                        input.options(),
                        input.enabled(),
                        input.version()));
    }

    static Attribute toDomain(AttributeDefinitionDTO input) {
        require(input.type() != null, "请选择属性类型");
        var type = Attribute.Type.valueOf(input.type());
        var options =
                input.options() == null
                        ? List.<Attribute.Option>of()
                        : input.options().stream()
                                .map(o -> new Attribute.Option(o.id(), o.label(), o.enabled()))
                                .toList();
        return new Attribute(
                input.key(),
                input.name(),
                type,
                input.unit(),
                input.digits(),
                input.min(),
                input.max(),
                options,
                input.enabled());
    }

    public static AttributeDefinitionDTO toDTO(Attribute attribute, int version) {
        return new AttributeDefinitionDTO(
                attribute.key(),
                attribute.name(),
                attribute.type().name(),
                attribute.unit(),
                attribute.digits(),
                attribute.min(),
                attribute.max(),
                attribute.options().stream()
                        .map(o -> new AttributeDefinitionDTO.Option(o.id(), o.label(), o.enabled()))
                        .toList(),
                attribute.enabled(),
                version);
    }
}
