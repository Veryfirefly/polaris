package com.xsdq.polaris.infrastructure.transaction;

import java.util.UUID;

public record CleanupTask(String id, Kind kind, long targetId, Long sessionVersion, int failures) {
  public enum Kind { SESSION, ROLE, PERMISSION }

  static CleanupTask create(Kind kind, long targetId, Long version) {
    return new CleanupTask(UUID.randomUUID().toString(), kind, targetId, version, 0);
  }
}
