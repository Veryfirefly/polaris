package com.xsdq.polaris.infrastructure.mapper;

import com.xsdq.polaris.infrastructure.transaction.CleanupTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CleanupTaskMapper {
  int enqueue(CleanupTask task);
  List<String> due();
  int claim(@Param("id") String id, @Param("claim") String claim);
  CleanupTask findClaim(@Param("id") String id, @Param("claim") String claim);
  int complete(@Param("id") String id, @Param("claim") String claim);
  int fail(@Param("id") String id, @Param("claim") String claim, @Param("error") String error,
           @Param("delay") int delay, @Param("terminal") boolean terminal);
  long overdueCount();
}
