package com.xsdq.polaris.infrastructure.mapper;

import com.xsdq.polaris.application.audit.event.AuditEvent;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AuditTaskMapper {
  record Task(String payload, int failures) {}

  void enqueue(@Param("id") String id, @Param("payload") String payload);
  List<String> due();
  int claim(@Param("id") String id, @Param("claim") String claim);
  Task load(@Param("id") String id, @Param("claim") String claim);
  int complete(@Param("id") String id, @Param("claim") String claim);
  void append(@Param("e") AuditEvent event, @Param("env") Map<String, String> environment);
  void fail(@Param("id") String id, @Param("claim") String claim, @Param("delay") int delay,
            @Param("error") String error, @Param("terminal") boolean terminal);
  long overdue();
  int purge();
}
