package com.xsdq.polaris.domain.product.model.product;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;

import java.math.BigDecimal;
import java.util.*;

public record Product(String name, long categoryId, Long brandId, Kind kind, Strategy strategy) {
    public enum Kind {
        GOODS,
        SERVICE
    }

    public enum Strategy {
        BATCH,
        FIFO
    }

    public record SpuId(long value) {}

    public Product {
        name = text(name, 96);
        require(categoryId > 0 && kind != null, "请选择分类及类型");
        require((kind == Kind.SERVICE) == (strategy == null), "仅实物商品需要默认出库策略");
    }

    public static Product create(
            String name, long categoryId, Long brandId, Kind kind, Strategy strategy) {
        return new Product(name, categoryId, brandId, kind, strategy);
    }

    public boolean changesDefaultStrategy(Product next) {
        require(kind == next.kind, "不可切换商品类型");
        return strategy != next.strategy;
    }

    public record Unit(String name, BigDecimal factor, BigDecimal price, List<String> barcodes) {
        public Unit {
            name = text(name, 24);
            require(
                    factor != null
                            && factor.signum() > 0
                            && factor.scale() <= 6
                            && factor.precision() - factor.scale() <= 14,
                    "换算系数须为正数，最多六位小数");
            require(
                    price == null
                            || (price.signum() > 0
                                    && price.scale() <= 4
                                    && price.precision() - price.scale() <= 14),
                    "标准零售价必须大于零，最多四位小数");
            barcodes =
                    barcodes == null ? List.of() : barcodes.stream().map(s -> text(s, 80)).toList();
        }

        public BigDecimal sellingPrice(BigDecimal base) {
            return price == null
                    ? base.multiply(factor).setScale(4, java.math.RoundingMode.HALF_UP)
                    : price;
        }
    }

    public record Variant(
            SpuId spuId,
            String spec,
            Strategy strategy,
            boolean fractional,
            boolean trackMaterial,
            BigDecimal threshold,
            int warrantyMonths,
            boolean certificate,
            boolean enabled,
            List<Unit> units) {
        public boolean inheritsStrategy() {
            return strategy == null;
        }

        private Strategy effectiveStrategy(Strategy fallback) {
            return inheritsStrategy() ? fallback : strategy;
        }

        public boolean requiresEmptyStock(Variant next, Strategy fallback) {
            require(units.getFirst().name().equals(next.units.getFirst().name()), "已建档规格不能更换基础单位");
            return effectiveStrategy(fallback) != next.effectiveStrategy(fallback)
                    || fractional != next.fractional
                    || trackMaterial != next.trackMaterial;
        }

        public Variant relabel(String caption) {
            return new Variant(
                    spuId,
                    caption,
                    strategy,
                    fractional,
                    trackMaterial,
                    threshold,
                    warrantyMonths,
                    certificate,
                    enabled,
                    units);
        }

        public Variant {
            spec = text(spec, 2048);
            require(units != null && !units.isEmpty(), "至少配置基础单位");
            units = List.copyOf(units);
            require(
                    units.getFirst().factor.compareTo(BigDecimal.ONE) == 0
                            && units.getFirst().price != null,
                    "基础单位换算系数须为 1 且必须设置售价");
            require(warrantyMonths >= 0, "质保期限无效");
            require(!certificate || (!trackMaterial && !fractional), "单件凭证仅支持按件销售的商品");
            require(
                    threshold == null
                            || trackMaterial && threshold.signum() >= 0 && threshold.scale() <= 6,
                    "仅余料可配置非负阈值");
            var names = new HashSet<String>();
            var codes = new HashSet<String>();
            for (var u : units) {
                var retail = u.sellingPrice(units.getFirst().price());
                require(
                        retail.signum() > 0 && retail.precision() - retail.scale() <= 14,
                        "单位换算后的零售价必须为正且在允许范围内");
                require(names.add(u.name.toLowerCase(Locale.ROOT)), "单位重复");
                require(fractional || u.factor.stripTrailingZeros().scale() <= 0, "不可拆分的商品须使用整数换算");
                for (String code : u.barcodes) {
                    require(
                            !code.toUpperCase(Locale.ROOT).startsWith("SKU-")
                                    && codes.add(code.toUpperCase(Locale.ROOT)),
                            "厂家条码重复或使用了内部编码前缀");
                }
            }
        }
    }

    public void checkVariant(Variant v) {
        if (kind == Kind.SERVICE) {
            require(
                    !v.trackMaterial
                            && v.strategy == null
                            && !v.certificate
                            && v.warrantyMonths == 0,
                    "服务不使用批次、余料或实物质保");
        } else {
            require(
                    !v.trackMaterial
                            || Objects.requireNonNullElse(v.strategy, strategy) == Strategy.BATCH,
                    "余料管理必须使用实际批次");
        }
    }
}
