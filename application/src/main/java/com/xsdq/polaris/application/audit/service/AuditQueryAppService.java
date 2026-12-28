package com.xsdq.polaris.application.audit.service;

import com.xsdq.polaris.application.audit.dto.LoginLogDetailDTO;
import com.xsdq.polaris.application.audit.dto.LoginLogSummaryDTO;
import com.xsdq.polaris.application.audit.dto.OperationLogDetailDTO;
import com.xsdq.polaris.application.audit.dto.OperationLogSummaryDTO;
import com.xsdq.polaris.application.audit.port.LoginLogReader;
import com.xsdq.polaris.application.audit.port.OperationLogReader;
import com.xsdq.polaris.application.audit.query.AuditQuery;
import com.xsdq.polaris.application.transaction.ReadTransaction;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.common.response.PageData;

@ReadTransaction
public class AuditQueryAppService {
  private final LoginLogReader logins;
  private final OperationLogReader operations;

  public AuditQueryAppService(LoginLogReader logins, OperationLogReader operations) {
    this.logins = logins;
    this.operations = operations;
  }

  public PageData<LoginLogSummaryDTO> listLoginLogs(AuditQuery query) {
    return new PageData<>(logins.list(query), query.page(), query.size(), logins.count(query));
  }

  public LoginLogDetailDTO getLoginLog(long id) {
    return requireLog(logins.detail(id));
  }

  public PageData<OperationLogSummaryDTO> listOperationLogs(AuditQuery query) {
    return new PageData<>(
        operations.list(query), query.page(), query.size(), operations.count(query));
  }

  public OperationLogDetailDTO getOperationLog(long id) {
    return requireLog(operations.detail(id));
  }

  private static <T> T requireLog(T log) {
    if (log == null) throw new BizException(BizCode.NOT_FOUND, "审计记录不存在");
    return log;
  }
}
