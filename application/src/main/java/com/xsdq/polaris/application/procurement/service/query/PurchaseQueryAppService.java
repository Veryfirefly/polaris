package com.xsdq.polaris.application.procurement.service.query;

import com.xsdq.polaris.application.procurement.dto.PurchaseDashboardDTO;
import com.xsdq.polaris.application.procurement.port.PurchaseStorePort;
import com.xsdq.polaris.application.transaction.ReadTransaction;

public class PurchaseQueryAppService {
    private final PurchaseStorePort db;

    public PurchaseQueryAppService(PurchaseStorePort db) {
        this.db = db;
    }

    @ReadTransaction
    public PurchaseDashboardDTO dashboard() {
        return db.dashboard();
    }
}
