package com.xsdq.polaris.application.procurement.service.preparation;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;
import static com.xsdq.polaris.domain.procurement.policy.PurchaseAmountPolicy.money;

import static java.math.BigDecimal.ZERO;

import com.xsdq.polaris.application.procurement.assembler.PurchaseAssembler;
import com.xsdq.polaris.application.procurement.command.PurchaseSubmission;
import com.xsdq.polaris.application.procurement.command.order.CreatePurchaseOrderCommand;
import com.xsdq.polaris.application.procurement.command.receipt.ReceivePurchaseCommand;
import com.xsdq.polaris.application.procurement.dto.PendingOrderLineDTO;
import com.xsdq.polaris.application.procurement.dto.PurchaseLineDTO;
import com.xsdq.polaris.application.procurement.port.PurchaseStorePort;
import com.xsdq.polaris.application.product.contract.sku.SkuSnapshot;
import com.xsdq.polaris.application.product.contract.sku.SkuTradingPolicy;
import com.xsdq.polaris.application.transaction.ParticipatingWriteTransaction;
import com.xsdq.polaris.domain.procurement.model.order.PurchaseOrder;
import com.xsdq.polaris.domain.procurement.model.order.PurchaseOrder.Line;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PurchasePreparation {
    private final PurchaseStorePort db;
    private final SkuTradingPolicy skus;

    public PurchasePreparation(PurchaseStorePort db, SkuTradingPolicy skus) {
        this.db = db;
        this.skus = skus;
    }

    public record PreparedPurchase(
            PurchaseOrder purchase,
            PurchaseOrder sourceOrder,
            List<Line> lines,
            Map<Long, SkuSnapshot> rules) {}

    @ParticipatingWriteTransaction
    public PreparedPurchase prepareOrder(CreatePurchaseOrderCommand cmd) {
        checkLines(cmd);
        require(cmd.orderId() == null, "订单不能引用其他订单");
        return prepare(cmd, null);
    }

    @ParticipatingWriteTransaction
    public PreparedPurchase prepareReceipt(ReceivePurchaseCommand cmd) {
        checkLines(cmd);
        var order = cmd.orderId() == null ? null : db.load(cmd.orderId());
        return prepare(cmd, order);
    }

    private void checkLines(PurchaseSubmission cmd) {
        require(
                cmd.lines() != null && !cmd.lines().isEmpty() && cmd.lines().size() <= 500,
                "请添加 1 至 500 行商品");
    }

    private PreparedPurchase prepare(PurchaseSubmission cmd, PurchaseOrder order) {
        long supplier = order == null ? cmd.supplierId() : order.supplier().value();
        long channel = order == null ? cmd.channelId() : order.channel().value();
        require(db.available(supplier, channel), "供应商或渠道不可用");
        var pending = new HashMap<Long, PendingOrderLineDTO>();
        if (order != null) db.pending(cmd.orderId()).forEach(p -> pending.put(p.id(), p));
        var rules = lockSkus(cmd);
        var lines = prepareLines(cmd, order, pending, rules);
        var purchase =
                PurchaseOrder.create(
                        cmd.code(),
                        supplier,
                        channel,
                        lines,
                        money(cmd.fee() == null ? ZERO : cmd.fee()));
        return new PreparedPurchase(purchase, order, List.copyOf(lines), Map.copyOf(rules));
    }

    private Map<Long, SkuSnapshot> lockSkus(PurchaseSubmission cmd) {
        var rules = new HashMap<Long, SkuSnapshot>();
        cmd.lines().stream()
                .map(PurchaseLineDTO::skuId)
                .distinct()
                .sorted()
                .forEach(id -> rules.put(id, skus.lockSku(new SkuId(id))));
        return rules;
    }

    private List<Line> prepareLines(
            PurchaseSubmission cmd,
            PurchaseOrder order,
            Map<Long, PendingOrderLineDTO> pending,
            Map<Long, SkuSnapshot> rules) {
        List<Line> lines = new ArrayList<>();
        for (var detail : cmd.lines()) {
            var rule = rules.get(detail.skuId());
            require(rule.enabled(), "停用的商品不能采购");
            var pendingLine = order == null ? null : pending.remove(detail.orderLineId());
            require(
                    order == null
                            ? detail.orderLineId() == null
                            : pendingLine != null && pendingLine.skuId() == detail.skuId(),
                    "订单行与商品不匹配或重复");
            Line line;
            if (pendingLine == null) {
                var unit = text(detail.unit(), 24);
                line =
                        PurchaseAssembler.toLine(
                                rule.sku(), detail, unit, skus.factor(rule.sku(), unit));
            } else {
                line = PurchaseAssembler.toLine(rule.sku(), detail, pendingLine);
                require(
                        pendingLine.received().add(line.qty()).compareTo(pendingLine.qty()) <= 0,
                        "超过订单可收数量");
                db.receiveLine(pendingLine.id(), line.qty());
            }
            lines.add(line);
        }
        return lines;
    }
}
