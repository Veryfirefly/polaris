package com.xsdq.polaris.infrastructure.repository.cache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

public final class AfterCommit {
  private static final Logger LOG = LoggerFactory.getLogger(AfterCommit.class);

  private AfterCommit() {}

  public static void run(Runnable action) {
    if (!TransactionSynchronizationManager.isSynchronizationActive()) {
      retry(action);
      return;
    }
    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
      @Override public void afterCommit() { retry(action); }
    });
  }

  private static void retry(Runnable action) {
    for (int attempt = 1; attempt <= 3; attempt++) {
      try {
        action.run();
        return;
      } catch (RuntimeException ex) {
        LOG.warn("提交后的缓存清理失败，第 {} 次尝试。鉴权以数据库为准", attempt, ex);
      }
    }
  }
}
