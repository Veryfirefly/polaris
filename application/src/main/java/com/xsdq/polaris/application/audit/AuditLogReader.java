package com.xsdq.polaris.application.audit;

import java.util.List;

public interface AuditLogReader {
  List<AuditLog> list(boolean login, AuditQuery query);
  long count(boolean login, AuditQuery query);
  AuditLog.Detail detail(boolean login, long id);
}
