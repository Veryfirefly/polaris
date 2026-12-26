package com.xsdq.polaris.application.audit;

import com.xsdq.polaris.application.transaction.ReadTransaction;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.common.response.PageData;

@ReadTransaction
public class AuditQueryService {
  private final AuditLogReader reader;

  public AuditQueryService(AuditLogReader reader) { this.reader = reader; }

  public PageData<AuditLog> page(boolean login, AuditQuery query) {
    return new PageData<>(reader.list(login, query), query.page(), query.size(), reader.count(login, query));
  }

  public AuditLog.Detail detail(boolean login, long id) {
    var detail = reader.detail(login, id);
    if (detail == null) throw new BizException(BizCode.NOT_FOUND, "审计记录不存在");
    return detail;
  }
}
