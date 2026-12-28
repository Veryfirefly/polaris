package com.xsdq.polaris.application.inventory.service.movement;

import static com.xsdq.polaris.common.validation.Preconditions.text;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.inventory.port.StockOperationStore;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.transaction.ParticipatingWriteTransaction;

import java.util.Map;

public class StockOperationRecorder {
    private final StockOperationStore operations;
    private final OperatorContext user;

    public StockOperationRecorder(StockOperationStore operations, OperatorContext user) {
        this.operations = operations;
        this.user = user;
    }

    @ParticipatingWriteTransaction
    public void claim(String code, String action, String ref, String note) {
        operations.claim(text(code, 64), action, text(ref, 96), user.currentId().value(), note);
        AuditFacts.change(null, Map.of(), Map.of("operation", code, "action", action));
    }
}
