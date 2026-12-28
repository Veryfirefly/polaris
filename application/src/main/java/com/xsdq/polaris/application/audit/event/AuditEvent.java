package com.xsdq.polaris.application.audit.event;

import java.time.LocalDateTime;
import java.util.UUID;

/** 仅允许已脱敏、长度受限的不可变字段越过异步边界。 */
public record AuditEvent(
    String eventId,
    String requestId,
    LocalDateTime createTime,
    Long operatorId,
    Long userId,
    String account,
    String nickname,
    String ipAddr,
    String userAgent,
    String result,
    String failureReason,
    String eventType,
    Long targetId,
    String operationName,
    String permissionCode,
    String reqMethod,
    String url,
    String parameter,
    String response,
    String changes,
    String sessionState) {

  /** 仅用于创建事件，落库载荷仍使用原有扁平字段。 */
  public record Request(String requestId, String ipAddr, String userAgent) {}

  public record Operator(Long id, String account, String nickname) {}

  public static AuditEvent login(
      Request request,
      Long operatorId,
      Long userId,
      String account,
      String eventType,
      String failureReason) {
    return new AuditEvent(
        UUID.randomUUID().toString(),
        request.requestId(),
        LocalDateTime.now(),
        operatorId,
        userId,
        account,
        null,
        request.ipAddr(),
        request.userAgent(),
        failureReason == null ? "SUCCESS" : "FAILURE",
        failureReason,
        eventType,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null);
  }

  public static AuditEvent operation(
      Request request,
      Operator operator,
      String result,
      Long targetId,
      String operationName,
      String permissionCode,
      String method,
      String url,
      String parameter,
      String response,
      String changes,
      String sessionState) {
    return new AuditEvent(
        UUID.randomUUID().toString(),
        request.requestId(),
        LocalDateTime.now(),
        operator.id(),
        operator.id(),
        operator.account(),
        operator.nickname(),
        request.ipAddr(),
        request.userAgent(),
        result,
        "SUCCESS".equals(result) ? null : result,
        null,
        targetId,
        operationName,
        permissionCode,
        method,
        url,
        parameter,
        response,
        changes,
        sessionState);
  }
}
