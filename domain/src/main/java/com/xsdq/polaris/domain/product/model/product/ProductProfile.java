package com.xsdq.polaris.domain.product.model.product;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;

import com.xsdq.polaris.domain.product.model.attribute.Attribute;

import java.util.*;
import java.util.stream.Collectors;

/** 同款商品的所有规格同时校验，保留每条规格与 SKU 的一一对应关系。 */
public record ProductProfile(
        String model, List<Field> fields, Map<String, List<String>> common, List<Detail> details) {
    public record Field(String key, boolean variant, Attribute custom) {
        public Field {
            Attribute.identifier(key);
            require(custom == null || key.equals(custom.key()), "自定义属性编码不匹配");
        }

        public Attribute resolve(Map<String, Attribute> library) {
            var definition = custom == null ? library.get(key) : custom;
            require(definition != null, "属性不存在，请刷新");
            return definition;
        }
    }

    public record Detail(Long id, String model, Map<String, List<String>> values) {
        public Detail {
            model = clean(model);
            values = copy(values);
        }

        public Detail bind(long id) {
            return new Detail(id, model, values);
        }
    }

    private static Map<String, List<String>> copy(Map<String, List<String>> values) {
        if (values == null) return Map.of();
        var map = new HashMap<String, List<String>>();
        values.forEach(
                (k, v) -> {
                    require(v != null && v.stream().allMatch(Objects::nonNull), "属性值不能为空");
                    map.put(k, List.copyOf(v));
                });
        return Map.copyOf(map);
    }

    private static String clean(String model) {
        return model == null || model.isBlank() ? "" : text(model, 96);
    }

    public ProductProfile {
        model = clean(model);
        fields = List.copyOf(fields);
        common = copy(common);
        details = List.copyOf(details);
        require(!details.isEmpty(), "至少保留一个规格");
        require(fields.stream().map(Field::key).distinct().count() == fields.size(), "不能重复选择属性");
    }

    public Map<Long, Detail> existing() {
        var index = new HashMap<Long, Detail>();
        for (var row : details)
            if (row.id != null) require(index.put(row.id, row) == null, "SKU 重复提交");
        return index;
    }

    public Set<String> axes() {
        return fields.stream().filter(Field::variant).map(Field::key).collect(Collectors.toSet());
    }

    public boolean uses(String key) {
        return fields.stream().anyMatch(f -> f.key.equals(key));
    }

    public List<String> read(Detail detail, String key) {
        return detail.values.getOrDefault(key, common.getOrDefault(key, List.of()));
    }

    public String caption(Detail detail, Map<String, Attribute> library) {
        if (detail.values.isEmpty()) return "默认规格";
        return fields.stream()
                .filter(Field::variant)
                .map(
                        f -> {
                            var a = f.resolve(library);
                            return a.name() + " " + a.display(detail.values.get(f.key));
                        })
                .collect(Collectors.joining(" · "));
    }

    public ProductProfile checked(Map<String, Attribute> library, ProductProfile before) {
        var old = before == null ? Map.<Long, Detail>of() : before.existing();
        require(existing().keySet().equals(old.keySet()), "不能移除或替换已有 SKU");
        var shared = new LinkedHashMap<String, List<String>>();
        var names = new HashSet<String>();
        var axes = axes();
        for (var f : fields) {
            var a = f.resolve(library);
            if (f.custom != null) {
                boolean unchanged =
                        before != null
                                && before.fields.stream()
                                        .anyMatch(prior -> f.custom.equals(prior.custom));
                if (!unchanged) {
                    require(!library.containsKey(f.key), "不可覆盖属性库中已有的定义");
                    f.custom.validateBounds();
                }
            }
            require(names.add(a.name()), "同一商品的属性名称不能重复");
            require(a.enabled() || before != null && before.uses(f.key), "不可新增已停用属性");
            if (!f.variant && common.containsKey(f.key)) {
                var original =
                        before == null
                                ? List.<String>of()
                                : before.read(before.details.getFirst(), f.key);
                shared.put(f.key, a.normalize(common.get(f.key), original));
            }
        }
        require(shared.keySet().equals(common.keySet()), "公共属性配置不匹配");
        if (before != null) {
            for (var field : before.fields) {
                var current = fields.stream().filter(f -> f.key.equals(field.key)).findFirst();
                if (field.custom != null && current.isPresent() && current.get().custom != null)
                    require(field.custom.equals(current.get().custom), "已有自定义属性不能直接替换定义");
                if (field.custom != null && current.isPresent())
                    field.custom.checkReplacement(current.get().resolve(library), true);
                if (!field.variant || axes.contains(field.key)) continue;
                var original = before.details.getFirst().values.get(field.key);
                require(
                        before.details.stream()
                                        .allMatch(d -> original.equals(d.values.get(field.key)))
                                && original.equals(shared.get(field.key)),
                        "转为公共属性必须保留所有 SKU 一致的原值");
            }
        }
        var unique = new HashSet<Map<String, List<String>>>();
        var normalized = new ArrayList<Detail>();
        for (var row : details) {
            require(row.values.keySet().equals(axes), "所有规格属性必须填写完整");
            var values = new HashMap<String, List<String>>();
            for (var f : fields)
                if (f.variant) {
                    var previous =
                            row.id == null
                                    ? List.<String>of()
                                    : before.read(old.get(row.id), f.key);
                    values.put(
                            f.key, f.resolve(library).normalize(row.values.get(f.key), previous));
                }
            require(unique.add(values), "同一商品的规格组合不能重复");
            normalized.add(new Detail(row.id, row.model, values));
        }
        return new ProductProfile(model, fields, shared, normalized);
    }

    public boolean requiresCorrection(ProductProfile previous, Long id) {
        var old = previous.existing().get(id);
        var row = existing().get(id);
        if (!old.model.equals(row.model)) return true;
        for (var key : axes()) {
            var original = previous.read(old, key);
            if (!original.isEmpty() && !original.equals(row.values.get(key))) return true;
        }
        return false;
    }

    public ProductProfile correctSpecification(Detail changed, Map<String, Attribute> definitions) {
        require(changed.id() != null && existing().containsKey(changed.id()), "规格不存在");
        var rows =
                details.stream().map(row -> changed.id().equals(row.id()) ? changed : row).toList();
        var after = new ProductProfile(model, fields, common, rows).checked(definitions, this);
        require(!after.equals(this), "规格未发生变化");
        return after;
    }
}
