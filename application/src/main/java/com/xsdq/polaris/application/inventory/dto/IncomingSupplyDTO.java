package com.xsdq.polaris.application.inventory.dto;

import java.math.BigDecimal;

public record IncomingSupplyDTO(long id, long skuId, BigDecimal remaining, long operatorId) {}
