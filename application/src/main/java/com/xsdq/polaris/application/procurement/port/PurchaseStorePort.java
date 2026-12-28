package com.xsdq.polaris.application.procurement.port;

import com.xsdq.polaris.application.procurement.command.AdjustPurchaseCostCommand;
import com.xsdq.polaris.application.procurement.command.PurchaseReturnCommand;
import com.xsdq.polaris.application.procurement.command.SavePurchasePartnerCommand;
import com.xsdq.polaris.application.procurement.command.settlement.SettlePurchaseReturnCommand;
import com.xsdq.polaris.application.procurement.dto.PendingOrderLineDTO;
import com.xsdq.polaris.application.procurement.dto.PurchaseDashboardDTO;
import com.xsdq.polaris.application.procurement.dto.PurchaseLineDTO;
import com.xsdq.polaris.application.procurement.dto.ReceivedLineDTO;
import com.xsdq.polaris.domain.procurement.model.order.PurchaseOrder;
import com.xsdq.polaris.domain.procurement.model.receipt.Receipt;
import com.xsdq.polaris.domain.procurement.model.returns.PurchaseReturn;

import java.math.BigDecimal;
import java.util.*;

public interface PurchaseStorePort {
    PurchaseDashboardDTO dashboard();

    long partner(SavePurchasePartnerCommand input, boolean supplier);

    boolean available(long supplierId, long channelId);

    PurchaseOrder load(long orderId);

    List<PendingOrderLineDTO> pending(long orderId);

    long order(PurchaseOrder order, List<PurchaseOrder.Line> lines, long operator);

    void progress(long id, PurchaseOrder order, String reason);

    void receiveLine(long id, BigDecimal qty);

    List<ReceivedLineDTO> received(long id);

    void restoreLine(long line, BigDecimal qty);

    long receipt(Receipt receipt, Long orderId, long operator);

    long entry(long id, Receipt.Entry entry, PurchaseLineDTO detail);

    void returned(PurchaseReturnCommand input, BigDecimal cost, long operator);

    PurchaseReturn lockReturn(long id);

    void settle(SettlePurchaseReturnCommand input, PurchaseReturn result, long operator);

    void adjust(AdjustPurchaseCostCommand input, BigDecimal stockDelta, long operator);
}
