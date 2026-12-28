package com.xsdq.polaris.application.audit.dto;

import java.time.LocalDateTime;

public record LoginLogSummaryDTO(
    long id,
    LocalDateTime createTime,
    String requestId,
    String account,
    String eventType,
    String ipAddr,
    String country,
    String province,
    String city,
    String result) {}
