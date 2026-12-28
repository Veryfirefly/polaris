package com.xsdq.polaris.application.inventory.port;

import com.xsdq.polaris.application.inventory.dto.StockCountSnapshotDTO;
import com.xsdq.polaris.domain.inventory.model.defect.Defect;

import java.math.BigDecimal;

public interface DefectStore {
    Defect defect(long id);

    boolean defectChanged(StockCountSnapshotDTO b);

    int defectStart(String code, Defect d, String source, String ref, String reason, long user);

    int defectUpdate(Defect d);

    int defectLog(
            long id, String action, BigDecimal qty, BigDecimal amount, String reason, long user);
}
