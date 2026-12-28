package com.xsdq.polaris.domain.product.model.attribute;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/** 属性及其稳定的选项标识。数值采用十进制文本，展示名称不参与规格判重。 */
public record Attribute(
        String key,
        String name,
        Type type,
        String unit,
        int digits,
        BigDecimal min,
        BigDecimal max,
        List<Option> options,
        boolean enabled) {
    public enum Type {
        TEXT,
        INTEGER,
        DECIMAL,
        SINGLE,
        MULTIPLE,
        BOOLEAN,
        RANGE
    }

    public record Option(String id, String label, boolean enabled) {
        public Option {
            id = identifier(id);
            label = text(label, 60);
        }
    }

    public static String identifier(String key) {
        require(key != null && key.matches("[a-zA-Z0-9_-]{1,48}"), "属性或选项编码无效");
        return key;
    }

    public Attribute {
        key = identifier(key);
        name = text(name, 64);
        unit = unit == null ? "" : unit.trim();
        require(type != null && unit.length() <= 16, "属性类型或单位无效");
        options = options == null ? List.of() : List.copyOf(options);
        boolean enumeration = type == Type.SINGLE || type == Type.MULTIPLE;
        require(enumeration == !options.isEmpty(), "请检查枚举选项");
        require(
                options.stream().map(Option::id).distinct().count() == options.size()
                        && options.stream().map(Option::label).distinct().count() == options.size(),
                "枚举值不能重复");
        require(
                !enabled || !enumeration || options.stream().anyMatch(Option::enabled),
                "至少保留一个可用选项");
        require(digits >= 0 && digits <= 12 && (type != Type.INTEGER || digits == 0), "小数位数无效");
        require(min == null || max == null || min.compareTo(max) <= 0, "属性最小值不能超过最大值");
    }

    // 仅在写入定义时校验，历史记录还原时保留原始边界，供用户查看和修正。
    public void validateBounds() {
        if (type != Type.INTEGER) return;
        require(min == null || min.stripTrailingZeros().scale() <= 0, name + "的最小值必须为整数");
        require(max == null || max.stripTrailingZeros().scale() <= 0, name + "的最大值必须为整数");
    }

    public void checkReplacement(Attribute next, boolean used) {
        if (!used) return;
        require(type == next.type && unit.equals(next.unit), "已引用的属性不能更改类型或单位");
        for (var o : options)
            require(next.options.stream().anyMatch(n -> n.id.equals(o.id)), "已引用的选项只能停用");
    }

    private BigDecimal number(String raw) {
        require(raw != null && raw.matches("[+-]?[0-9]{1,24}(\\.[0-9]{1,20})?"), name + " 请输入数值");
        var v = new BigDecimal(raw).stripTrailingZeros();
        require(
                v.scale() <= digits
                        && (min == null || v.compareTo(min) >= 0)
                        && (max == null || v.compareTo(max) <= 0),
                name + " 超出取值范围或精度");
        return v;
    }

    private Option option(String id) {
        return options.stream()
                .filter(o -> o.id.equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(name + " 选项不存在"));
    }

    public List<String> normalize(List<String> values, List<String> previous) {
        require(
                values != null && !values.isEmpty() && values.stream().allMatch(Objects::nonNull),
                name + " 必填");
        require(
                type == Type.MULTIPLE || values.size() == (type == Type.RANGE ? 2 : 1),
                name + " 取值数量错误");
        var value = values.getFirst();
        var normalized =
                switch (type) {
                    case INTEGER, DECIMAL -> List.of(number(value).toPlainString());
                    case RANGE -> {
                        var from = number(value);
                        var to = number(values.getLast());
                        require(from.compareTo(to) <= 0, name + " 区间起点不能大于终点");
                        yield List.of(from.toPlainString(), to.toPlainString());
                    }
                    case TEXT -> List.of(text(value, 128));
                    case BOOLEAN -> {
                        require(value.equals("true") || value.equals("false"), name + " 请选择是或否");
                        yield List.of(value);
                    }
                    case SINGLE, MULTIPLE -> {
                        for (String v : values)
                            require(option(v).enabled || previous.contains(v), name + " 选项已停用");
                        yield values.stream().distinct().sorted().toList();
                    }
                };
        require(enabled || normalized.equals(previous), name + " 已停用");
        return normalized;
    }

    public String display(List<String> values) {
        return switch (type) {
            case SINGLE, MULTIPLE ->
                    values.stream().map(v -> option(v).label()).collect(Collectors.joining("、"));
            case BOOLEAN -> values.getFirst().equals("true") ? "是" : "否";
            default -> String.join(" ~ ", values) + (unit.isEmpty() ? "" : " " + unit);
        };
    }
}
