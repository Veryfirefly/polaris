package com.xsdq.polaris.application.procurement.command;

import com.xsdq.polaris.application.procurement.dto.PurchaseLineDTO;

import java.math.BigDecimal;
import java.util.List;

/** 下单和入库共用的单据字段。 */
public interface PurchaseSubmission {
    String code();

    long supplierId();

    long channelId();

    Long orderId();

    BigDecimal fee();

    BigDecimal orderFee();

    List<PurchaseLineDTO> lines();
}
