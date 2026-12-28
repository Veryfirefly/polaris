package com.xsdq.polaris.application.audit.port;

import com.xsdq.polaris.application.audit.dto.LoginLogDetailDTO;
import com.xsdq.polaris.application.audit.dto.LoginLogSummaryDTO;
import com.xsdq.polaris.application.audit.query.AuditQuery;
import java.util.List;

public interface LoginLogReader {
  List<LoginLogSummaryDTO> list(AuditQuery query);

  long count(AuditQuery query);

  LoginLogDetailDTO detail(long id);
}
