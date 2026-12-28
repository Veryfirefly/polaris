package com.xsdq.polaris.infrastructure.repository;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import com.xsdq.polaris.application.procurement.command.AdjustPurchaseCostCommand;
import com.xsdq.polaris.application.procurement.command.PurchaseReturnCommand;
import com.xsdq.polaris.application.procurement.command.SavePurchasePartnerCommand;
import com.xsdq.polaris.application.procurement.command.settlement.SettlePurchaseReturnCommand;
import com.xsdq.polaris.application.procurement.dto.PendingOrderLineDTO;
import com.xsdq.polaris.application.procurement.dto.PurchaseDashboardDTO;
import com.xsdq.polaris.application.procurement.dto.PurchaseLineDTO;
import com.xsdq.polaris.application.procurement.dto.ReceivedLineDTO;
import com.xsdq.polaris.application.procurement.port.PurchaseStorePort;
import com.xsdq.polaris.domain.procurement.model.order.ChannelId;
import com.xsdq.polaris.domain.procurement.model.order.PurchaseOrder;
import com.xsdq.polaris.domain.procurement.model.order.SupplierId;
import com.xsdq.polaris.domain.procurement.model.receipt.Receipt;
import com.xsdq.polaris.domain.procurement.model.returns.PurchaseReturn;
import com.xsdq.polaris.infrastructure.mapper.CatalogMapper.Key;
import com.xsdq.polaris.infrastructure.mapper.PurchaseMapper;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@Repository
public class PurchaseStore implements PurchaseStorePort {
    private final PurchaseMapper db;

    public PurchaseStore(PurchaseMapper db) {
        this.db = db;
    }

    public PurchaseDashboardDTO dashboard() {
        return new PurchaseDashboardDTO(
                db.suppliers(),
                db.channels(),
                db.orders(),
                db.lines(),
                db.receipts(),
                db.batches(),
                db.returns(),
                db.payments(),
                db.adjustments(),
                db.demands());
    }

    public long partner(SavePurchasePartnerCommand p, boolean supplier) {
        if (p.id() != null) {
            require(db.updatePartner(p, supplier) == 1, "供应商或渠道不存在");
            return p.id();
        }
        var key = new Key();
        db.partner(p, supplier, key);
        return key.id;
    }

    public boolean available(long s, long c) {
        return db.available(s, c);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public PurchaseOrder load(long id) {
        var b = db.lock(id);
        require(b != null, "订单不存在");
        return new PurchaseOrder(
                b.code(),
                new SupplierId(b.supplierId()),
                new ChannelId(b.channelId()),
                b.amount(),
                b.fee(),
                b.allocated(),
                b.receivedAmount(),
                b.state());
    }

    public List<PendingOrderLineDTO> pending(long id) {
        return db.pending(id);
    }

    public long order(PurchaseOrder o, List<PurchaseOrder.Line> lines, long user) {
        var key = new Key();
        db.insertOrder(o, user, key);
        lines.forEach(l -> db.insertLine(key.id, l));
        return key.id;
    }

    public void progress(long id, PurchaseOrder o, String reason) {
        require(db.progress(id, o, reason) == 1, "订单已变更");
    }

    public void receiveLine(long id, BigDecimal qty) {
        require(db.receiveLine(id, qty) == 1, "可收数量已变化");
    }

    public List<ReceivedLineDTO> received(long id) {
        return db.received(id);
    }

    public void restoreLine(long line, BigDecimal qty) {
        require(db.restoreLine(line, qty) == 1, "无法恢复订单余量");
    }

    public long receipt(Receipt r, Long orderId, long user) {
        var key = new Key();
        db.receipt(r, orderId, user, key);
        return key.id;
    }

    public long entry(long id, Receipt.Entry e, PurchaseLineDTO d) {
        var key = new Key();
        db.entry(id, e, d, e.cost(), key);
        return key.id;
    }

    public void returned(PurchaseReturnCommand r, BigDecimal cost, long user) {
        require(db.returned(r, cost, user) == 1, "仅可退回原采购批次");
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public PurchaseReturn lockReturn(long id) {
        return db.lockReturn(id);
    }

    public void settle(SettlePurchaseReturnCommand p, PurchaseReturn result, long user) {
        db.payment(p, user);
        require(db.settle(p.returnId(), result) == 1, "退款单已变更");
    }

    public void adjust(AdjustPurchaseCostCommand a, BigDecimal diff, long user) {
        db.adjust(a, diff, user);
    }
}
