package com.xsdq.polaris.application.procurement.command.order;

public record ClosePurchaseOrderCommand(String reason, boolean cancelFee) {}
