package com.xsdq.polaris.domain.inventory.model.batch;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import static java.math.RoundingMode.HALF_UP;

import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.math.BigDecimal;

public record Batch(
        BatchId id,
        SkuId sku,
        BigDecimal originalQty,
        BigDecimal qty,
        BigDecimal cost,
        BigDecimal totalCost,
        BigDecimal reserved) {
    public record Movement(Batch next, BigDecimal quantity, BigDecimal amount) {}

    public Batch {
        require(
                qty.compareTo(reserved) >= 0
                        && reserved.signum() >= 0
                        && cost.signum() >= 0
                        && totalCost.signum() >= 0,
                "库存不足或存在预占");
    }

    public static Batch create(SkuId sku, BigDecimal quantity, BigDecimal cost) {
        require(quantity.signum() > 0 && cost.signum() >= 0, "数量或成本无效");
        return new Batch(null, sku, quantity, quantity, cost, cost, BigDecimal.ZERO);
    }

    public BigDecimal available() {
        return qty.subtract(reserved);
    }

    public Batch reserve(BigDecimal change) {
        return new Batch(id, sku, originalQty, qty, cost, totalCost, reserved.add(change));
    }

    public Movement issue(BigDecimal quantity) {
        require(quantity.signum() > 0 && quantity.compareTo(available()) <= 0, "批次可用库存不足");
        var amount = cost.multiply(quantity).divide(qty, 2, HALF_UP);
        return new Movement(
                new Batch(
                        id,
                        sku,
                        originalQty,
                        qty.subtract(quantity),
                        cost.subtract(amount),
                        totalCost,
                        reserved),
                quantity.negate(),
                amount.negate());
    }

    public Movement adjust(BigDecimal difference) {
        require(difference.signum() != 0, "成本调整不能为零");
        var adjusted = totalCost.add(difference);
        var stock = adjusted.multiply(qty).divide(originalQty, 2, HALF_UP);
        return new Movement(
                new Batch(id, sku, originalQty, qty, stock, adjusted, reserved),
                BigDecimal.ZERO,
                stock.subtract(cost));
    }

    /** 按原流水的有符号数量和成本冲回，避免重新分摊产生尾差。 */
    public Movement reverseIssue(BigDecimal issuedQuantity, BigDecimal issuedCost) {
        var next =
                new Batch(
                        id,
                        sku,
                        originalQty,
                        qty.subtract(issuedQuantity),
                        cost.subtract(issuedCost),
                        totalCost,
                        reserved);
        return new Movement(next, issuedQuantity.negate(), issuedCost.negate());
    }
}
