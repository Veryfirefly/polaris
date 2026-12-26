package com.xsdq.polaris.infrastructure.mapper;

import com.xsdq.polaris.application.audit.*;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AuditLogMapper extends AuditLogReader {
  @Override List<AuditLog> list(@Param("login") boolean login, @Param("q") AuditQuery query);
  @Override long count(@Param("login") boolean login, @Param("q") AuditQuery query);
  @Override AuditLog.Detail detail(@Param("login") boolean login, @Param("id") long id);
}
