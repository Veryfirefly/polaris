package com.xsdq.polaris.infrastructure.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xsdq.polaris.application.audit.event.AuditEvent;
import com.xsdq.polaris.infrastructure.mapper.AuditTaskMapper;
import jakarta.annotation.PreDestroy;
import java.util.UUID;
import java.util.concurrent.*;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** 处理已持久化的任务，首次消费与定时补偿共用认领和幂等逻辑。 */
@Component
public class AuditWorker {
  private static final Logger LOG = LoggerFactory.getLogger(AuditWorker.class);
  private final ScheduledExecutorService scanner =
      Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().name("audit-recovery").factory());
  private final AuditTaskTransactions transactions;
  private final AuditTaskMapper tasks;
  private final AuditEnrichment enrichment;
  private final ObjectMapper json;
  private final int attempts;

  public AuditWorker(AuditTaskTransactions transactions, AuditTaskMapper tasks, AuditEnrichment enrichment,
                     ObjectMapper json, @Value("${polaris.audit.max-attempts:8}") int attempts) {
    this.tasks = tasks;
    this.enrichment = enrichment;
    this.json = json;
    this.attempts = attempts;
    this.transactions = transactions;
  }

  @EventListener(ApplicationReadyEvent.class)
  void start() {
    scanner.scheduleWithFixedDelay(this::poll, 5, 5, TimeUnit.SECONDS);
  }

  @PreDestroy
  void close() {
    scanner.shutdown();
    try {
      if (!scanner.awaitTermination(5, TimeUnit.SECONDS)) scanner.shutdownNow();
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
    }
  }

  void poll() {
    try {
      tasks.due().forEach(this::process);
      long overdue = tasks.overdue();
      if (overdue > 0) LOG.warn("event=audit_backlog count={}", overdue);
      tasks.purge();
    } catch (RuntimeException failure) {
      LOG.error("event=audit_scan_failed error={}", failure.getClass().getSimpleName());
    }
  }

  void process(String id) {
    String claim = UUID.randomUUID().toString();
    try {
      if (tasks.claim(id, claim) == 0) return;
      var task = tasks.load(id, claim);
      if (task == null) return;
      try {
        var event = json.readValue(task.payload(), AuditEvent.class);
        if (!id.equals(event.eventId())) throw new IllegalStateException("审计任务标识不一致");
        try (var ignored = MDC.putCloseable("requestId", event.requestId())) {
          var environment = enrichment.describe(event.ipAddr(), event.userAgent());
          transactions.run(() -> {
            // 先按租约锁定并清空任务，再追加日志，任意一步失败均回滚。
            if (tasks.complete(id, claim) == 1) tasks.append(event, environment);
          });
        }
      } catch (Exception failure) {
        boolean terminal = task.failures() + 1 >= attempts;
        int delay = Math.min(3600, 5 << Math.min(10, task.failures()));
        String error = failure.getClass().getSimpleName();
        tasks.fail(id, claim, delay, error, terminal);
        LOG.error("event=audit_task_failure eventId={} failures={} terminal={} error={}",
            id, task.failures() + 1, terminal, error);
      }
    } catch (RuntimeException failure) {
      LOG.error("event=audit_storage_unavailable eventId={} error={}", id, failure.getClass().getSimpleName());
    }
  }
}
