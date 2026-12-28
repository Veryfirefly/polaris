package com.xsdq.polaris.application.audit.port;

import com.xsdq.polaris.application.audit.dto.OperationLogDetailDTO;
import com.xsdq.polaris.application.audit.dto.OperationLogSummaryDTO;
import com.xsdq.polaris.application.audit.query.AuditQuery;
import java.util.List;

public interface OperationLogReader {
  List<OperationLogSummaryDTO> list(AuditQuery query);

  long count(AuditQuery query);

  OperationLogDetailDTO detail(long id);
}
