package com.xsdq.polaris.application.product.service.attribute;

import com.xsdq.polaris.domain.product.model.attribute.Attribute;
import com.xsdq.polaris.domain.product.repository.ProfileRepository;

import java.util.LinkedHashMap;
import java.util.Map;

public class AttributeLibrary {
    private final ProfileRepository profiles;

    public AttributeLibrary(ProfileRepository profiles) {
        this.profiles = profiles;
    }

    public Map<String, Attribute> definitions() {
        var index = new LinkedHashMap<String, Attribute>();
        profiles.attributes().forEach((key, r) -> index.put(key, r.value()));
        return index;
    }
}
