package com.xsdq.polaris.console.web;

import com.xsdq.polaris.application.audit.dto.LoginLogSummaryDTO;
import com.xsdq.polaris.application.audit.dto.OperationLogSummaryDTO;
import java.time.LocalDateTime;

/** 保持两类审计接口的历史字段及空值语义。 */
public record AuditLogSummaryResponse(
    long id,
    LocalDateTime createTime,
    String requestId,
    String account,
    String nickname,
    String eventType,
    String operationName,
    String reqMethod,
    String ipAddr,
    String country,
    String province,
    String city,
    String result) {
  public static AuditLogSummaryResponse from(LoginLogSummaryDTO row) {
    return new AuditLogSummaryResponse(
        row.id(),
        row.createTime(),
        row.requestId(),
        row.account(),
        null,
        row.eventType(),
        null,
        null,
        row.ipAddr(),
        row.country(),
        row.province(),
        row.city(),
        row.result());
  }

  public static AuditLogSummaryResponse from(OperationLogSummaryDTO row) {
    return new AuditLogSummaryResponse(
        row.id(),
        row.createTime(),
        row.requestId(),
        row.account(),
        row.nickname(),
        null,
        row.operationName(),
        row.reqMethod(),
        row.ipAddr(),
        row.country(),
        row.province(),
        row.city(),
        row.result());
  }
}
