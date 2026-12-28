package com.xsdq.polaris.domain.procurement.model.receipt;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.domain.procurement.model.order.PurchaseOrder.*;

import static java.math.RoundingMode.HALF_UP;

import com.xsdq.polaris.domain.procurement.model.order.PurchaseOrder;

import java.math.BigDecimal;
import java.util.*;

public record Receipt(PurchaseOrder purchase, BigDecimal orderFee, List<Entry> entries) {
    public record Entry(Line line, BigDecimal actual, BigDecimal orderFee, BigDecimal fee) {
        public Entry {
            require(
                    actual != null
                            && actual.signum() > 0
                            && actual.stripTrailingZeros().scale() <= 6,
                    "实收数量必须为正且不超过六位小数");
            require(line.subtotal().add(orderFee).add(fee).signum() >= 0, "入库成本不能为负");
        }

        public BigDecimal cost() {
            return line.subtotal().add(orderFee).add(fee);
        }
    }

    public static Receipt create(
            PurchaseOrder purchase,
            List<Line> lines,
            List<BigDecimal> actual,
            BigDecimal orderFee,
            List<BigDecimal> overrides) {
        var byOrder = allocate(lines, orderFee);
        var byReceipt = allocate(lines, purchase.fee());
        List<Entry> entries = new ArrayList<>();
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = 0; i < lines.size(); i++) {
            var line = lines.get(i);
            var qty = actual.get(i) == null ? line.factor().multiply(line.qty()) : actual.get(i);
            var fee = overrides.get(i) == null ? byReceipt.get(i) : overrides.get(i);
            require(fee.scale() <= 2, "分摊金额最多两位小数");
            entries.add(new Entry(line, qty, byOrder.get(i), fee));
            sum = sum.add(fee);
        }
        require(sum.compareTo(purchase.fee()) == 0, "入库费用分摊合计不符");
        return new Receipt(purchase, orderFee, List.copyOf(entries));
    }

    // 按累计占比取整后求差，避免多行舍入使最后一行出现反向尾差。
    public static List<BigDecimal> allocate(List<Line> lines, BigDecimal amount) {
        var total = lines.stream().map(Line::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<BigDecimal> result = new ArrayList<>();
        BigDecimal cumulative = BigDecimal.ZERO, assigned = BigDecimal.ZERO;
        for (int i = 0; i < lines.size(); i++) {
            cumulative = cumulative.add(lines.get(i).subtotal());
            var target =
                    total.signum() == 0
                            ? amount.multiply(BigDecimal.valueOf(i + 1))
                                    .divide(BigDecimal.valueOf(lines.size()), 2, HALF_UP)
                            : amount.multiply(cumulative).divide(total, 2, HALF_UP);
            result.add(target.subtract(assigned));
            assigned = target;
        }
        return result;
    }
}
