package com.xsdq.polaris.infrastructure.audit;

import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/** 任务入队和消费各自使用独立短事务。 */
@Component
final class AuditTaskTransactions {
  private final TransactionTemplate transaction;

  AuditTaskTransactions(PlatformTransactionManager manager) {
    transaction = new TransactionTemplate(manager);
    transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    transaction.setTimeout(10);
  }

  void run(Runnable task) {
    transaction.executeWithoutResult(status -> task.run());
  }
}
