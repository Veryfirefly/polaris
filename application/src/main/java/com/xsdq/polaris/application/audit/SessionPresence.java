package com.xsdq.polaris.application.audit;

@FunctionalInterface
public interface SessionPresence {
  boolean active(long userId, long version);
}
