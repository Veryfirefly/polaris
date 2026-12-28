package com.xsdq.polaris.application.procurement.service.partner;

import static com.xsdq.polaris.common.validation.Preconditions.text;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.procurement.command.SavePurchasePartnerCommand;
import com.xsdq.polaris.application.procurement.port.PurchaseStorePort;
import com.xsdq.polaris.application.transaction.WriteTransaction;

import java.util.Map;

public class PurchasePartnerAppService {
    private final PurchaseStorePort db;

    public PurchasePartnerAppService(PurchaseStorePort db) {
        this.db = db;
    }

    @WriteTransaction
    public long saveSupplier(SavePurchasePartnerCommand input) {
        return save(input, true);
    }

    @WriteTransaction
    public long saveChannel(SavePurchasePartnerCommand input) {
        return save(input, false);
    }

    private long save(SavePurchasePartnerCommand input, boolean supplier) {
        var partner =
                new SavePurchasePartnerCommand(
                        input.id(),
                        text(input.name(), 96),
                        input.contact(),
                        input.phone(),
                        !Boolean.FALSE.equals(input.enabled()));
        var id = db.partner(partner, supplier);
        AuditFacts.change(
                id, Map.of(), Map.of("name", partner.name(), "enabled", partner.enabled()));
        return id;
    }
}
