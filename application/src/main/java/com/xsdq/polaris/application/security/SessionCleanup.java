package com.xsdq.polaris.application.security;

public interface SessionCleanup {
  void session(long userId, long revokedVersion);
}
