package com.xsdq.polaris.application.inventory.dto;

import java.util.List;
import java.util.Map;

public record InventoryDashboardDTO(
        List<Map<String, Object>> levels,
        List<Map<String, Object>> batches,
        List<Map<String, Object>> rolls,
        List<Map<String, Object>> flows,
        List<Map<String, Object>> reservations,
        List<Map<String, Object>> counts,
        List<Map<String, Object>> defects,
        List<Map<String, Object>> defectSummary,
        List<Map<String, Object>> notices,
        List<Map<String, Object>> allocations,
        List<Map<String, Object>> losses) {}
