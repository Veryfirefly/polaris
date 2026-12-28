package com.xsdq.polaris.application.procurement.assembler;

import com.xsdq.polaris.application.procurement.dto.PendingOrderLineDTO;
import com.xsdq.polaris.application.procurement.dto.PurchaseLineDTO;
import com.xsdq.polaris.domain.procurement.model.order.PurchaseOrder;
import com.xsdq.polaris.domain.procurement.model.order.PurchaseOrder.Line;
import com.xsdq.polaris.domain.procurement.model.receipt.Receipt;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import java.math.BigDecimal;
import java.util.List;

public final class PurchaseAssembler {
    private PurchaseAssembler() {}

    public static Line toLine(SkuId sku, PurchaseLineDTO input, String unit, BigDecimal factor) {
        return new Line(sku, unit, factor, input.qty(), input.price());
    }

    public static Line toLine(SkuId sku, PurchaseLineDTO input, PendingOrderLineDTO pending) {
        return new Line(sku, pending.unitName(), pending.factor(), input.qty(), pending.price());
    }

    public static Receipt toReceipt(
            PurchaseOrder order,
            List<Line> lines,
            List<PurchaseLineDTO> details,
            BigDecimal share) {
        return Receipt.create(
                order,
                lines,
                details.stream().map(PurchaseLineDTO::actual).toList(),
                share,
                details.stream().map(PurchaseLineDTO::fee).toList());
    }
}
