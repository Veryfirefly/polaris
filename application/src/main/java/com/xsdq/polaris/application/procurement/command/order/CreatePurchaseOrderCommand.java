package com.xsdq.polaris.application.procurement.command.order;

import com.xsdq.polaris.application.procurement.command.PurchaseSubmission;
import com.xsdq.polaris.application.procurement.dto.PurchaseLineDTO;

import java.math.BigDecimal;
import java.util.List;

public record CreatePurchaseOrderCommand(
        String code,
        long supplierId,
        long channelId,
        Long orderId,
        BigDecimal fee,
        BigDecimal orderFee,
        List<PurchaseLineDTO> lines)
        implements PurchaseSubmission {}
