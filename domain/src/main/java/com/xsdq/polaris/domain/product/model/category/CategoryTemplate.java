package com.xsdq.polaris.domain.product.model.category;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import com.xsdq.polaris.domain.product.model.attribute.Attribute;

import java.util.*;

public record CategoryTemplate(long categoryId, List<Entry> fields) {
    public record Entry(String key, Boolean variant, boolean hidden, boolean inherited) {
        public Entry {
            Attribute.identifier(key);
            require(inherited || variant != null, "请选择默认用途");
        }
    }

    public CategoryTemplate {
        fields = List.copyOf(fields);
        require(fields.stream().map(Entry::key).distinct().count() == fields.size(), "模板属性重复");
    }

    public void validate(Map<String, Attribute> library, CategoryTemplate old) {
        for (var field : fields) {
            var attribute = library.get(field.key);
            require(
                    attribute != null
                            && (attribute.enabled()
                                    || old != null
                                            && old.fields.stream()
                                                    .anyMatch(e -> e.key.equals(field.key))),
                    "请选择有效的属性");
        }
    }
}
