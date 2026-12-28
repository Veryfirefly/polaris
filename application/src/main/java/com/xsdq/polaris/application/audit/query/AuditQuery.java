package com.xsdq.polaris.application.audit.query;

import java.time.LocalDate;

public record AuditQuery(Integer page, Integer size, String keyword, String ip, String eventType,
                         String operationName, String result, String requestId, LocalDate start, LocalDate end) {
  public AuditQuery {
    page = page == null ? 1 : page;
    size = size == null ? 10 : size;
    if (page < 1 || size < 1 || size > 100 || start != null && end != null && end.isBefore(start)) {
      throw new IllegalArgumentException("请检查分页参数与日期范围");
    }
  }

  public long offset() { return (page - 1L) * size; }
}
