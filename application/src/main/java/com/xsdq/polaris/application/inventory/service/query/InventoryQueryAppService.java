package com.xsdq.polaris.application.inventory.service.query;

import com.xsdq.polaris.application.inventory.dto.InventoryDashboardDTO;
import com.xsdq.polaris.application.inventory.port.InventoryQueryReader;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.transaction.ReadTransaction;

public class InventoryQueryAppService {
    private final InventoryQueryReader queries;
    private final OperatorContext user;

    public InventoryQueryAppService(InventoryQueryReader queries, OperatorContext user) {
        this.queries = queries;
        this.user = user;
    }

    @ReadTransaction
    public InventoryDashboardDTO dashboard(boolean costs) {
        return new InventoryDashboardDTO(
                queries.levels(),
                queries.batches(costs),
                queries.rolls(),
                queries.flows(costs),
                queries.reservations(),
                queries.counts(),
                queries.defects(costs),
                queries.defectSummary(costs),
                queries.notices(user.currentId().value()),
                queries.allocations(),
                queries.losses(costs));
    }
}
