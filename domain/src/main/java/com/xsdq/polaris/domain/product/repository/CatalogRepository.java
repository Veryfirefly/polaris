package com.xsdq.polaris.domain.product.repository;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;
import static com.xsdq.polaris.domain.product.model.product.Product.*;

import com.xsdq.polaris.domain.product.model.product.Product;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.util.List;

public interface CatalogRepository {
    record Family(SpuId id, Product product, int version) {}

    record Item(SkuId id, String code, Variant variant, int version) {}

    Family lock(SpuId id);

    List<Item> variants(SpuId id);

    long save(Family family);

    long save(Item item, long operator);

    long saveReference(Reference reference);

    boolean validReference(boolean brand, long id);

    record Reference(boolean brand, Long id, String name, Long parentId, boolean enabled) {
        public Reference {
            name = text(name, 64);
            require(!brand || parentId == null, "品牌只允许独立创建");
            require(parentId == null || !parentId.equals(id), "分类不能指向自身");
        }
    }
}
