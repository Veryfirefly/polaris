package com.xsdq.polaris.infrastructure.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xsdq.polaris.application.audit.event.AuditEvent;
import com.xsdq.polaris.application.audit.port.AuditPublisher;
import com.xsdq.polaris.infrastructure.mapper.AuditTaskMapper;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

/** 队列满或入库失败时仅记录脱敏告警，HTTP 线程不接管任务。 */
@Component
public class AuditPublisherImpl implements AuditPublisher {
  private static final Logger LOG = LoggerFactory.getLogger(AuditPublisherImpl.class);
  private final ThreadPoolExecutor writer =
      new ThreadPoolExecutor(
          2,
          2,
          0,
          TimeUnit.SECONDS,
          new ArrayBlockingQueue<>(1024),
          Thread.ofPlatform().name("audit-writer-", 1).factory());
  private final AuditTaskTransactions transactions;
  private final AuditTaskMapper tasks;
  private final ObjectMapper json;
  private final AuditWorker worker;

  public AuditPublisherImpl(
      AuditTaskTransactions transactions,
      AuditTaskMapper tasks,
      ObjectMapper json,
      AuditWorker worker) {
    this.transactions = transactions;
    this.tasks = tasks;
    this.json = json;
    this.worker = worker;
  }

  @Override
  public void publish(AuditEvent event) {
    try {
      writer.execute(() -> persist(event));
    } catch (RejectedExecutionException rejected) {
      alert(event, rejected);
    }
  }

  private void persist(AuditEvent event) {
    try (var ignored = MDC.putCloseable("requestId", event.requestId())) {
      String payload = json.writeValueAsString(event);
      transactions.run(() -> tasks.enqueue(event.eventId(), payload));
    } catch (Exception failure) {
      alert(event, failure);
      return;
    }
    worker.process(event.eventId());
  }

  private void alert(AuditEvent event, Exception failure) {
    LOG.error(
        "event=audit_enqueue_failed eventId={} requestId={} error={}",
        event.eventId(),
        event.requestId(),
        failure.getClass().getSimpleName());
  }

  @PreDestroy
  void close() {
    writer.shutdown();
    try {
      if (!writer.awaitTermination(10, TimeUnit.SECONDS)) writer.shutdownNow();
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
    }
  }
}
