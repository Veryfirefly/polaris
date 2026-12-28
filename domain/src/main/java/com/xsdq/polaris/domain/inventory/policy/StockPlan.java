package com.xsdq.polaris.domain.inventory.policy;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import static java.math.BigDecimal.ZERO;

import com.xsdq.polaris.domain.inventory.model.batch.Batch;
import com.xsdq.polaris.domain.inventory.repository.StockRepository.Material;

import java.math.BigDecimal;
import java.util.*;

/** 所有输入都取自同一次 SKU 写锁内。批次可用量已扣指定占用，另扣未指定批次的占用。 */
public final class StockPlan {
    private StockPlan() {}

    /** 建议和实分各自保留快照，避免事务提交前覆盖审计所需的原值。 */
    public record Arrival(Map<Long, BigDecimal> suggested, Map<Long, BigDecimal> assigned) {
        public Arrival {
            suggested = snapshot(suggested);
            assigned = assigned == null ? suggested : snapshot(assigned);
        }

        private static Map<Long, BigDecimal> snapshot(Map<Long, BigDecimal> amounts) {
            var copy = new LinkedHashMap<Long, BigDecimal>();
            amounts.forEach(
                    (id, qty) -> {
                        require(id != null && qty != null && qty.signum() > 0, "请选择有效的需求并填写正数");
                        copy.put(id, qty.stripTrailingZeros());
                    });
            return Collections.unmodifiableMap(copy);
        }

        public boolean adjusted() {
            return !suggested.equals(assigned);
        }
    }

    public static BigDecimal available(List<Batch> batches, BigDecimal floating) {
        return batches.stream()
                .map(Batch::available)
                .reduce(ZERO, BigDecimal::add)
                .subtract(floating);
    }

    public static Material select(
            List<Material> materials, Long materialId, Long batchId, BigDecimal qty) {
        return materials.stream()
                .filter(
                        m ->
                                (materialId == null || materialId == m.id())
                                        && (batchId == null || batchId == m.batch())
                                        && m.available().compareTo(qty) >= 0)
                .min(Comparator.comparing(Material::available).thenComparingLong(Material::id))
                .orElse(null);
    }

    public static List<Batch.Movement> issue(
            List<Batch> batches, Long batchId, BigDecimal qty, BigDecimal floating) {
        require(
                qty.signum() > 0 && available(batches, floating).compareTo(qty) >= 0,
                "可用库存不足，不能使用其他业务的预占");
        var left = qty;
        var result = new ArrayList<Batch.Movement>();
        for (var b : batches) {
            if (batchId != null && b.id().value() != batchId) continue;
            var now = b.available().min(left);
            if (now.signum() > 0) result.add(b.issue(now));
            left = left.subtract(now);
            if (left.signum() == 0) break;
        }
        require(left.signum() == 0, "指定批次可用数量不足");
        return List.copyOf(result);
    }
}
