package com.xsdq.polaris.application.identity.port;

public interface SessionCleanup {
  void session(long userId, long revokedVersion);
}
