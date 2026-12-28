package com.xsdq.polaris.domain.product.repository;

import com.xsdq.polaris.domain.product.model.attribute.Attribute;
import com.xsdq.polaris.domain.product.model.category.CategoryTemplate;
import com.xsdq.polaris.domain.product.model.product.Product.*;
import com.xsdq.polaris.domain.product.model.product.ProductProfile;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.util.*;

public interface ProfileRepository {
    record Revision<T>(T value, int version) {}

    void lockCatalog();

    Map<String, Revision<Attribute>> attributes();

    Map<Long, Revision<CategoryTemplate>> templates();

    Map<Long, ProductProfile> profiles();

    ProductProfile profile(SpuId id);

    void save(Attribute definition, int version);

    void save(CategoryTemplate template, int version);

    void save(SpuId id, ProductProfile profile);

    void correct(
            SkuId skuId, ProductProfile before, ProductProfile after, String reason, long operator);
}
