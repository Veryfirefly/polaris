package com.xsdq.polaris.application.procurement.dto;

import java.util.List;
import java.util.Map;

public record PurchaseDashboardDTO(
        List<Map<String, Object>> suppliers,
        List<Map<String, Object>> channels,
        List<Map<String, Object>> orders,
        List<Map<String, Object>> lines,
        List<Map<String, Object>> receipts,
        List<Map<String, Object>> batches,
        List<Map<String, Object>> returns,
        List<Map<String, Object>> payments,
        List<Map<String, Object>> adjustments,
        List<Map<String, Object>> demands) {}
