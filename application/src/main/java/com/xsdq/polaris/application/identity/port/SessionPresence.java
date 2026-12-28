package com.xsdq.polaris.application.identity.port;

@FunctionalInterface
public interface SessionPresence {
  boolean active(long userId, long version);
}
