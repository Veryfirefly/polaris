package com.xsdq.polaris.application.audit.capture;

import java.util.*;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 请求线程上的审计事实。事务重试或回滚时丢弃该轮变更，调用方只取最终提交的快照。
 */
public final class AuditFacts implements AutoCloseable {
  public record Change(String field, Object before, Object after) {}
  public record Session(String type, long userId, String account) {}

  private static final ThreadLocal<AuditFacts> CURRENT = new ThreadLocal<>();
  private final List<Change> changes = new ArrayList<>();
  private final List<Session> sessions = new ArrayList<>();
  private Long targetId;
  private Long loginId;
  private String reason;
  private String sessionState;

  private AuditFacts() {}

  public static AuditFacts open() {
    var facts = new AuditFacts();
    CURRENT.set(facts);
    return facts;
  }

  public static void identify(long id) {
    var facts = CURRENT.get();
    if (facts != null) facts.loginId = id;
  }

  public static void failure(String reason) {
    var facts = CURRENT.get();
    if (facts != null) facts.reason = reason;
  }

  public static void session(String type, long id, String account, String presence) {
    var facts = CURRENT.get();
    if (facts == null) return;
    committed(() -> {
      facts.sessionState = presence;
      if (type != null) facts.sessions.add(new Session(type, id, account));
    });
  }

  public static void change(Long id, Map<String, Object> before, Map<String, Object> after) {
    var facts = CURRENT.get();
    if (facts == null) return;
    var fields = new LinkedHashSet<>(before.keySet());
    fields.addAll(after.keySet());
    var delta = fields.stream().filter(k -> !Objects.equals(before.get(k), after.get(k)))
        .map(k -> new Change(k, before.get(k), after.get(k))).toList();
    committed(() -> {
      facts.targetId = id;
      facts.changes.addAll(delta);
    });
  }

  private static void committed(Runnable work) {
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
        @Override public void afterCommit() { work.run(); }
      });
    }
  }

  public Long loginId() { return loginId; }
  public Long targetId() { return targetId; }
  public String reason() { return reason; }
  public String sessionState() { return sessionState; }
  public List<Change> changes() { return List.copyOf(changes); }
  public List<Session> sessions() { return List.copyOf(sessions); }

  @Override public void close() { CURRENT.remove(); }
}
