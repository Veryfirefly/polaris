package com.xsdq.polaris.application.inventory.port;

import com.xsdq.polaris.application.inventory.dto.StockFlowDTO;

import java.time.LocalDateTime;
import java.util.List;

public interface StockOperationStore {
    int claim(String code, String action, String ref, long user, String reason);

    boolean used(String code);

    LocalDateTime now();

    StockFlowDTO flow(long id);

    int reverse(long id, String code);

    Long source(long batchId);

    List<Long> openingFlows(String code);

    boolean affected(long batchId, Long line);
}
