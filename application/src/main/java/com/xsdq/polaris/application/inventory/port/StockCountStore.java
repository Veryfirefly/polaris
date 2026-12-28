package com.xsdq.polaris.application.inventory.port;

import com.xsdq.polaris.application.inventory.command.count.StartStockCountCommand;
import com.xsdq.polaris.application.inventory.dto.StockCountSnapshotDTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface StockCountStore {
    int countStart(StartStockCountCommand c, long user);

    StockCountSnapshotDTO snapshot(long id);

    int countFinish(
            long id,
            BigDecimal expected,
            BigDecimal actual,
            LocalDateTime at,
            String reason,
            long user);

    BigDecimal delta(StockCountSnapshotDTO b, LocalDateTime at);
}
