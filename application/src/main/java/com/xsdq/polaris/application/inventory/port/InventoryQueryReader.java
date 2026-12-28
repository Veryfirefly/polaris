package com.xsdq.polaris.application.inventory.port;

import java.util.List;
import java.util.Map;

public interface InventoryQueryReader {
    List<Map<String, Object>> levels();

    List<Map<String, Object>> batches(boolean costs);

    List<Map<String, Object>> rolls();

    List<Map<String, Object>> flows(boolean costs);

    List<Map<String, Object>> reservations();

    List<Map<String, Object>> allocations();

    List<Map<String, Object>> notices(long user);

    List<Map<String, Object>> counts();

    List<Map<String, Object>> defects(boolean costs);

    List<Map<String, Object>> defectSummary(boolean costs);

    List<Map<String, Object>> losses(boolean costs);
}
