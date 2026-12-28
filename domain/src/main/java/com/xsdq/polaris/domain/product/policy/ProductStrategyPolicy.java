package com.xsdq.polaris.domain.product.policy;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import com.xsdq.polaris.domain.product.model.product.Product.Strategy;
import com.xsdq.polaris.domain.product.model.product.Product.Variant;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class ProductStrategyPolicy {
    private ProductStrategyPolicy() {}

    public record Impact(String code, Variant variant, String stockBlocker) {}

    public static void checkDefaultChange(Strategy next, List<Impact> impacts) {
        var blocked = new ArrayList<String>();
        for (var impact : impacts) {
            var variant = impact.variant();
            if (!variant.inheritsStrategy()) continue;
            if (impact.stockBlocker() != null
                    || (variant.trackMaterial() && next != Strategy.BATCH)) {
                blocked.add(
                        impact.code()
                                + " "
                                + Objects.requireNonNullElse(impact.stockBlocker(), "已开启余料管理"));
            }
        }
        require(blocked.isEmpty(), "以下规格不可切换策略：" + String.join("、", blocked));
    }

    public static void checkVariantChange(String blocker) {
        require(blocker == null, "请先清空库存及占用：" + blocker);
    }
}
