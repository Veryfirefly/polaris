package com.xsdq.polaris.domain.procurement.model.order;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;

import static java.math.RoundingMode.HALF_UP;

import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.math.BigDecimal;
import java.util.*;

public record PurchaseOrder(
        String code,
        SupplierId supplier,
        ChannelId channel,
        BigDecimal amount,
        BigDecimal fee,
        BigDecimal allocated,
        BigDecimal receivedAmount,
        String state) {
    public record OrderId(long value) {}

    public record Line(
            SkuId sku, String unit, BigDecimal factor, BigDecimal qty, BigDecimal price) {
        public Line {
            require(
                    sku.value() > 0 && qty != null && qty.signum() > 0 && qty.scale() <= 6,
                    "采购数量必须为正数");
            require(price != null && price.signum() >= 0 && price.scale() <= 4, "单价无效");
            require(factor != null && factor.signum() > 0, "请选择有效包装");
        }

        public BigDecimal subtotal() {
            return qty.multiply(price).setScale(2, HALF_UP);
        }
    }

    public record Receiving(PurchaseOrder order, BigDecimal share) {}

    public static PurchaseOrder create(
            String code, long supplier, long channel, List<Line> lines, BigDecimal fee) {
        require(supplier > 0 && channel > 0 && !lines.isEmpty(), "请指定供货方、渠道与明细");
        BigDecimal amount =
                lines.stream().map(Line::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        require(amount.add(fee).signum() >= 0, "折扣超过商品总额");
        return new PurchaseOrder(
                text(code, 64),
                new SupplierId(supplier),
                new ChannelId(channel),
                amount,
                fee,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                "OPEN");
    }

    public Receiving receive(BigDecimal value, boolean last, BigDecimal manualShare) {
        require(state.equals("OPEN"), "订单已收齐或关闭");
        var received = receivedAmount.add(value);
        var outstanding = fee.subtract(allocated);
        var share =
                last
                        ? outstanding
                        : amount.signum() == 0
                                ? BigDecimal.ZERO
                                : fee.multiply(received)
                                        .divide(amount, 2, HALF_UP)
                                        .subtract(allocated);
        if (manualShare != null) share = manualShare;
        else if (share.signum() != fee.signum() && !last) share = BigDecimal.ZERO;
        require(
                (share.signum() == 0 || share.signum() == fee.signum())
                        && share.abs().compareTo(outstanding.abs()) <= 0,
                "超出订单待分摊额度");
        require(!last || share.compareTo(outstanding) == 0, "最后一次到货必须分摊全部余款");
        return new Receiving(
                new PurchaseOrder(
                        code,
                        supplier,
                        channel,
                        amount,
                        fee,
                        allocated.add(share),
                        received,
                        last ? "RECEIVED" : "OPEN"),
                share);
    }

    public PurchaseOrder close(boolean cancelFee) {
        require("OPEN".equals(state), "订单已关闭");
        require(cancelFee || allocated.compareTo(fee) == 0, "请先处理待分摊费用或确认取消未发生的费用");
        return new PurchaseOrder(
                code, supplier, channel, amount, fee, allocated, receivedAmount, "CLOSED");
    }

    public PurchaseOrder reverseReceipt(BigDecimal value, BigDecimal share) {
        require(!"CLOSED".equals(state), "订单已关闭，请办理专项调整");
        require(
                receivedAmount.compareTo(value) >= 0 && allocated.abs().compareTo(share.abs()) >= 0,
                "订单已收金额或已分摊金额不符");
        return new PurchaseOrder(
                code,
                supplier,
                channel,
                amount,
                fee,
                allocated.subtract(share),
                receivedAmount.subtract(value),
                "OPEN");
    }
}
