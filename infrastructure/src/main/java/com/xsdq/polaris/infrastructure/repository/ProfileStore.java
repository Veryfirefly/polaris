package com.xsdq.polaris.infrastructure.repository;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xsdq.polaris.domain.product.model.attribute.Attribute;
import com.xsdq.polaris.domain.product.model.category.CategoryTemplate;
import com.xsdq.polaris.domain.product.model.product.Product.*;
import com.xsdq.polaris.domain.product.model.product.ProductProfile;
import com.xsdq.polaris.domain.product.model.product.SkuId;
import com.xsdq.polaris.domain.product.repository.ProfileRepository;
import com.xsdq.polaris.infrastructure.mapper.ProfileMapper;
import com.xsdq.polaris.infrastructure.mapper.ProfileMapper.Document;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.*;

import java.util.*;

@Repository
public class ProfileStore implements ProfileRepository {
    private final ProfileMapper db;
    private final ObjectMapper json;

    public ProfileStore(ProfileMapper db, ObjectMapper json) {
        this.db = db;
        this.json = json;
    }

    private String encode(Object o) {
        try {
            return json.writeValueAsString(o);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("商品属性序列化失败", e);
        }
    }

    private <T> T decode(String data, Class<T> type) {
        try {
            return json.readValue(data, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("商品属性还原失败", e);
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void lockCatalog() {
        require(db.lockCatalog() == 1, "商品配置不可用");
    }

    public Map<String, Revision<Attribute>> attributes() {
        var result = new LinkedHashMap<String, Revision<Attribute>>();
        for (var d : db.attributes())
            result.put(
                    d.reference(),
                    new Revision<>(decode(d.payload(), Attribute.class), d.version()));
        return result;
    }

    public Map<Long, Revision<CategoryTemplate>> templates() {
        var result = new LinkedHashMap<Long, Revision<CategoryTemplate>>();
        for (var d : db.templates())
            result.put(
                    Long.valueOf(d.reference()),
                    new Revision<>(decode(d.payload(), CategoryTemplate.class), d.version()));
        return result;
    }

    public Map<Long, ProductProfile> profiles() {
        var result = new HashMap<Long, ProductProfile>();
        for (var d : db.profiles())
            result.put(Long.valueOf(d.reference()), decode(d.payload(), ProductProfile.class));
        return result;
    }

    public ProductProfile profile(SpuId id) {
        var raw = db.profile(id.value());
        require(raw != null, "未找到商品属性");
        return decode(raw, ProductProfile.class);
    }

    public void save(Attribute a, int version) {
        var d = new Document(a.key(), encode(a), version);
        require(
                (version == 0 ? db.insertAttribute(d, a.name()) : db.updateAttribute(d, a.name()))
                        == 1,
                "属性已变更，请刷新");
    }

    public void save(CategoryTemplate t, int version) {
        var d = new Document(String.valueOf(t.categoryId()), encode(t), version);
        require((version == 0 ? db.insertTemplate(d) : db.updateTemplate(d)) == 1, "模板已变更，请刷新");
    }

    public void save(SpuId id, ProductProfile p) {
        db.saveProfile(id.value(), encode(p));
    }

    public void correct(
            SkuId id, ProductProfile before, ProductProfile after, String reason, long operator) {
        db.correct(id.value(), encode(before), encode(after), reason, operator);
    }
}
