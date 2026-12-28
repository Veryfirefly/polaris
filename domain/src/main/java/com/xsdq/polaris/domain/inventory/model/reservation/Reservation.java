package com.xsdq.polaris.domain.inventory.model.reservation;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import static java.math.BigDecimal.ZERO;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record Reservation(
        long id,
        String code,
        String businessType,
        String referenceNo,
        long skuId,
        Long batchId,
        Long materialId,
        BigDecimal requested,
        BigDecimal held,
        BigDecimal used,
        BigDecimal released,
        LocalDateTime neededAt,
        LocalDateTime expiresAt,
        boolean paid,
        String state,
        long operatorId) {
    public Reservation {
        require(
                held.signum() >= 0
                        && used.signum() >= 0
                        && released.signum() >= 0
                        && held.add(used).add(released).compareTo(requested) <= 0,
                "无效占用数量");
    }

    public static Reservation create(
            String code,
            String businessType,
            String referenceNo,
            long skuId,
            Long batchId,
            Long materialId,
            BigDecimal requested,
            BigDecimal held,
            LocalDateTime neededAt,
            LocalDateTime expiresAt,
            boolean paid,
            long operatorId) {
        return new Reservation(
                0,
                code,
                businessType,
                referenceNo,
                skuId,
                batchId,
                materialId,
                requested,
                held,
                ZERO,
                ZERO,
                neededAt,
                expiresAt,
                paid,
                "OPEN",
                operatorId);
    }

    public record Arrival(Reservation original, Reservation additional) {}

    /** 指定批次仍有占用时，新批次只能承接缺口，原批次的历史领用和释放量不变。 */
    public Arrival replenish(long receivedBatch, Long material, BigDecimal quantity) {
        require("OPEN".equals(state), "预占已结束");
        require(quantity.signum() > 0 && quantity.compareTo(shortage()) <= 0, "分配超过实收或未关联的缺口");
        if (batchId != null && batchId != receivedBatch && held.signum() > 0) {
            var original = withAllocation(batchId, materialId, requested.subtract(quantity), held);
            var extra =
                    create(
                            "R-" + UUID.randomUUID(),
                            businessType,
                            referenceNo,
                            skuId,
                            receivedBatch,
                            material,
                            quantity,
                            quantity,
                            neededAt,
                            expiresAt,
                            paid,
                            operatorId);
            return new Arrival(original, extra);
        }
        Long bound =
                material != null || (batchId != null && held.signum() == 0) ? receivedBatch : null;
        return new Arrival(withAllocation(bound, material, requested, held.add(quantity)), null);
    }

    private Reservation withAllocation(
            Long batch, Long material, BigDecimal demand, BigDecimal reserved) {
        return new Reservation(
                id,
                code,
                businessType,
                referenceNo,
                skuId,
                batch,
                material,
                demand,
                reserved,
                used,
                released,
                neededAt,
                expiresAt,
                paid,
                state,
                operatorId);
    }

    public BigDecimal shortage() {
        return requested.subtract(held).subtract(used).subtract(released);
    }

    public Reservation consume(BigDecimal quantity, String reference) {
        require(reference.equals(referenceNo), "禁止领用其他业务的预占");
        return deduct(quantity, quantity, ZERO);
    }

    public Reservation release(BigDecimal quantity) {
        return deduct(quantity, ZERO, quantity);
    }

    public Reservation convertToShortage(BigDecimal quantity) {
        return deduct(quantity, ZERO, ZERO);
    }

    private Reservation deduct(BigDecimal quantity, BigDecimal issue, BigDecimal release) {
        require("OPEN".equals(state), "预占已结束");
        require(quantity.signum() >= 0, "无效占用数量");
        var nextUsed = used.add(issue);
        var nextReleased = released.add(release);
        boolean finished = nextUsed.add(nextReleased).compareTo(requested) == 0;
        return new Reservation(
                id,
                code,
                businessType,
                referenceNo,
                skuId,
                batchId,
                materialId,
                requested,
                held.subtract(quantity),
                nextUsed,
                nextReleased,
                neededAt,
                expiresAt,
                paid,
                finished ? "FULFILLED" : "OPEN",
                operatorId);
    }

    public Reservation cancel(boolean expired) {
        require("OPEN".equals(state), "预占已结束");
        require(!expired || !paid && "RETAIL".equals(businessType), "仅未付款零售预订允许自动释放");
        return new Reservation(
                id,
                code,
                businessType,
                referenceNo,
                skuId,
                batchId,
                materialId,
                requested,
                ZERO,
                used,
                requested.subtract(used),
                neededAt,
                expiresAt,
                paid,
                expired ? "EXPIRED" : "CANCELLED",
                operatorId);
    }

    public Reservation extend(LocalDateTime until, LocalDateTime now) {
        require(
                "OPEN".equals(state)
                        && until != null
                        && until.isAfter(now)
                        && (expiresAt == null || until.isAfter(expiresAt)),
                "请选择更晚的期限");
        return new Reservation(
                id,
                code,
                businessType,
                referenceNo,
                skuId,
                batchId,
                materialId,
                requested,
                held,
                used,
                released,
                neededAt,
                until,
                paid,
                state,
                operatorId);
    }
}
