package com.xsdq.polaris.infrastructure.transaction;

import com.xsdq.polaris.application.identity.port.SessionCleanup;
import com.xsdq.polaris.infrastructure.mapper.CleanupTaskMapper;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(propagation = Propagation.MANDATORY)
public class CleanupOutbox implements SessionCleanup {
  private final CleanupTaskMapper tasks;
  private final ApplicationEventPublisher events;

  public CleanupOutbox(CleanupTaskMapper tasks, ApplicationEventPublisher events) {
    this.tasks = tasks;
    this.events = events;
  }

  @Override
  public void session(long id, long version) {
    enqueue(CleanupTask.create(CleanupTask.Kind.SESSION, id, version));
  }

  public void role(long id) {
    enqueue(CleanupTask.create(CleanupTask.Kind.ROLE, id, null));
  }

  public void permission(long id) {
    enqueue(CleanupTask.create(CleanupTask.Kind.PERMISSION, id, null));
  }

  private void enqueue(CleanupTask task) {
    if (tasks.enqueue(task) != 1) throw new IllegalStateException("清理任务入库失败");
    events.publishEvent(task);
  }
}
