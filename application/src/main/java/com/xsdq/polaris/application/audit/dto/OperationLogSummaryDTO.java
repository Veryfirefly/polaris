package com.xsdq.polaris.application.audit.dto;

import java.time.LocalDateTime;

public record OperationLogSummaryDTO(
    long id,
    LocalDateTime createTime,
    String requestId,
    String account,
    String nickname,
    String operationName,
    String reqMethod,
    String ipAddr,
    String country,
    String province,
    String city,
    String result) {}
