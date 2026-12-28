package com.xsdq.polaris.application.product.service.attribute;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.product.assembler.ProductAttributeAssembler;
import com.xsdq.polaris.application.product.command.attribute.SaveAttributeCommand;
import com.xsdq.polaris.application.product.service.access.CatalogAccess;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.domain.product.repository.ProfileRepository;

import java.util.Map;

public class AttributeAppService {
    private final ProfileRepository profiles;
    private final AttributeLibrary library;
    private final CatalogAccess permissions;

    public AttributeAppService(
            ProfileRepository profiles, AttributeLibrary library, CatalogAccess permissions) {
        this.profiles = profiles;
        this.library = library;
        this.permissions = permissions;
    }

    @WriteTransaction
    public String define(SaveAttributeCommand input) {
        permissions.check("attribute");
        var value = ProductAttributeAssembler.toDomain(input);
        value.validateBounds();
        profiles.lockCatalog();
        var definitions = library.definitions();
        var old = definitions.put(value.key(), value);
        if (old != null) {
            require(input.version() > 0, "属性编码已被使用，请刷新后重试");
            var used =
                    profiles.templates().values().stream()
                            .anyMatch(
                                    t ->
                                            t.value().fields().stream()
                                                    .anyMatch(f -> f.key().equals(value.key())));
            var affected =
                    profiles.profiles().values().stream().filter(p -> p.uses(value.key())).toList();
            old.checkReplacement(value, used || !affected.isEmpty());
            for (var p : affected) p.checked(definitions, p);
        }
        profiles.save(value, input.version());
        AuditFacts.change(
                null,
                old == null ? Map.of() : Map.of("attribute", old),
                Map.of("attribute", value));
        return value.key();
    }
}
