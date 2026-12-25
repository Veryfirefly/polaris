package com.xsdq.polaris.infrastructure.transaction;

import com.xsdq.polaris.infrastructure.cache.PermissionCache;
import com.xsdq.polaris.infrastructure.cache.RoleCache;
import com.xsdq.polaris.infrastructure.cache.UserDetailsCache;
import com.xsdq.polaris.infrastructure.mapper.CleanupTaskMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import jakarta.annotation.PreDestroy;
import java.util.UUID;
import java.util.concurrent.RejectedExecutionException;

@Component
public class CleanupWorker {
  private static final Logger LOG = LoggerFactory.getLogger(CleanupWorker.class);
  private final CleanupTaskMapper tasks;
  private final UserDetailsCache sessions;
  private final RoleCache roles;
  private final PermissionCache permissions;
  private final TransactionTemplate transaction;
  private final ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
  private final int maxFailures;

  public CleanupWorker(CleanupTaskMapper tasks, UserDetailsCache sessions, RoleCache roles,
                       PermissionCache permissions, PlatformTransactionManager manager,
                       @Value("${polaris.cleanup.max-failures:8}") int maxFailures) {
    this.tasks = tasks;
    this.sessions = sessions;
    this.roles = roles;
    this.permissions = permissions;
    if (maxFailures < 1) throw new IllegalArgumentException("清理任务失败上限必须大于零");
    this.maxFailures = maxFailures;
    transaction = new TransactionTemplate(manager);
    transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    transaction.setTimeout(5);
    executor.setCorePoolSize(2);
    executor.setMaxPoolSize(2);
    executor.setQueueCapacity(128);
    executor.setThreadNamePrefix("cleanup-");
    executor.initialize();
  }

  @PreDestroy
  public void close() {
    executor.shutdown();
  }

  @TransactionalEventListener
  public void afterCommit(CleanupTask task) {
    submit(task.id());
  }

  @Scheduled(fixedDelayString = "${polaris.cleanup.poll-ms:5000}")
  public void poll() {
    for (String id : tasks.due()) {
      if (!submit(id)) break;
    }
  }

  @Scheduled(fixedDelay = 60000)
  public void monitor() {
    long overdue = tasks.overdueCount();
    if (overdue > 0) LOG.error("event=cleanup_backlog overdue={}", overdue);
  }

  private boolean submit(String id) {
    try {
      executor.execute(() -> process(id));
      return true;
    } catch (RejectedExecutionException ex) {
      LOG.warn("event=cleanup_deferred id={} reason=executor_busy", id);
      return false;
    }
  }

  // 短事务认领及确认。Redis 访问不占用数据库连接，过期认领由轮询恢复。
  void process(String id) {
    String claim = UUID.randomUUID().toString();
    try {
      CleanupTask task = transaction.execute(status ->
          tasks.claim(id, claim) == 1 ? tasks.findClaim(id, claim) : null);
      if (task == null) return;
      try {
        switch (task.kind()) {
          case ROLE -> roles.evict(task.targetId());
          case PERMISSION -> permissions.evict(task.targetId());
          case SESSION -> sessions.evict(task.targetId(), task.sessionVersion());
        }
      } catch (RuntimeException failure) {
        recordFailure(task, claim, failure);
        return;
      }
      transaction.executeWithoutResult(status -> tasks.complete(id, claim));
    } catch (RuntimeException failure) {
      LOG.error("event=cleanup_storage_failure id={} error={}", id, failure.getClass().getSimpleName());
    }
  }

  private void recordFailure(CleanupTask task, String claim, RuntimeException failure) {
    int attempts = task.failures() + 1;
    boolean terminal = attempts >= maxFailures;
    int delay = Math.min(3600, 5 << Math.min(10, task.failures()));
    String error = failure.getClass().getSimpleName();
    Integer changed = transaction.execute(status -> tasks.fail(task.id(), claim, error, delay, terminal));
    if (Integer.valueOf(1).equals(changed)) {
      LOG.atLevel(terminal ? Level.ERROR : Level.WARN)
          .log("event=cleanup_failure id={} kind={} attempts={} terminal={} error={}",
              task.id(), task.kind(), attempts, terminal, error);
    }
  }
}
