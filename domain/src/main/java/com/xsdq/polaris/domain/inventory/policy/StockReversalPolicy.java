package com.xsdq.polaris.domain.inventory.policy;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import com.xsdq.polaris.domain.inventory.model.batch.Batch;
import com.xsdq.polaris.domain.inventory.model.stock.StockPolicy;

import java.util.Set;

public final class StockReversalPolicy {
    private StockReversalPolicy() {}

    public record Original(long id, long latest, boolean reversed, String action) {}

    public static void checkOriginal(Original original) {
        require(
                original != null && !original.reversed() && original.id() == original.latest(),
                "原单已冲销或存在后续业务，请使用专项调整");
        require(
                Set.of("OPENING", "GAIN", "CORRECT", "LOSS").contains(original.action()),
                "需要在来源业务办理更正");
    }

    public static void checkBatch(Batch batch, StockPolicy rule) {
        require(batch.sku().equals(rule.sku()) && !rule.material(), "多行或余料业务请通过专项调整处理");
    }

    public static void checkFlowCount(int count) {
        require(count == 1, "多行或余料业务请通过专项调整处理");
    }
}
