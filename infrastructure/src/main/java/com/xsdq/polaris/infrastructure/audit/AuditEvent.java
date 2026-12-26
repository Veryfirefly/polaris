package com.xsdq.polaris.infrastructure.audit;

import java.time.LocalDateTime;

/** 仅允许已脱敏、长度受限的不可变字段越过异步边界。 */
public record AuditEvent(
    String eventId, String requestId, LocalDateTime createTime, Long operatorId, Long userId,
    String account, String nickname, String ipAddr, String userAgent, String result, String failureReason,
    String eventType, Long targetId, String operationName, String permissionCode, String reqMethod,
    String url, String parameter, String response, String changes, String sessionState) {
}
