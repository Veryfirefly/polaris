package com.xsdq.polaris.infrastructure.mapper;

import com.xsdq.polaris.application.audit.dto.OperationLogDetailDTO;
import com.xsdq.polaris.application.audit.dto.OperationLogSummaryDTO;
import com.xsdq.polaris.application.audit.query.AuditQuery;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface OperationLogMapper {
  List<OperationLogSummaryDTO> list(@Param("q") AuditQuery query);

  long count(@Param("q") AuditQuery query);

  OperationLogDetailDTO detail(@Param("id") long id);
}
