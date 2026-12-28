package com.xsdq.polaris.infrastructure.mapper;

import com.xsdq.polaris.application.audit.dto.LoginLogDetailDTO;
import com.xsdq.polaris.application.audit.dto.LoginLogSummaryDTO;
import com.xsdq.polaris.application.audit.query.AuditQuery;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface LoginLogMapper {
  List<LoginLogSummaryDTO> list(@Param("q") AuditQuery query);

  long count(@Param("q") AuditQuery query);

  LoginLogDetailDTO detail(@Param("id") long id);
}
