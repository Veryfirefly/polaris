package com.xsdq.polaris.domain.inventory.policy;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import static java.math.BigDecimal.ZERO;

import com.xsdq.polaris.domain.inventory.model.stock.StockPolicy;

import java.math.BigDecimal;
import java.util.List;

public final class MaterialReceiptPolicy {
    private MaterialReceiptPolicy() {}

    public static List<BigDecimal> validate(
            StockPolicy rule, BigDecimal qty, List<BigDecimal> lengths) {
        if (!rule.material()) {
            require(lengths == null || lengths.isEmpty(), "该商品不管理余料");
            return List.of();
        }
        require(
                lengths != null
                        && !lengths.isEmpty()
                        && lengths.stream()
                                        .map(rule::quantity)
                                        .reduce(ZERO, BigDecimal::add)
                                        .compareTo(qty)
                                == 0,
                "每卷或每根长度之和必须等于实收数量");
        return lengths;
    }
}
