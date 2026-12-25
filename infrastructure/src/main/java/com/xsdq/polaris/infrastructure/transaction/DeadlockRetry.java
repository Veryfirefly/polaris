package com.xsdq.polaris.infrastructure.transaction;

import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.common.errors.BizException;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.ProxyMethodInvocation;
import org.springframework.transaction.TransactionExecution;
import org.springframework.transaction.TransactionExecutionListener;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.sql.SQLException;
import java.util.concurrent.ThreadLocalRandom;

/** 在事务代理外重放整个用例。只接受本次物理事务已明确回滚的 MySQL 死锁。 */
final class DeadlockRetry implements MethodInterceptor, TransactionExecutionListener {
  private static final Logger LOG = LoggerFactory.getLogger(DeadlockRetry.class);
  private static final int MAX_ATTEMPTS = 3;
  private final ThreadLocal<Attempt> current = new ThreadLocal<>();

  private static final class Attempt {
    TransactionExecution transaction;
    boolean rolledBack;
  }

  @Override
  public void afterBegin(TransactionExecution transaction, Throwable failure) {
    Attempt attempt = current.get();
    if (attempt != null && attempt.transaction == null && failure == null) attempt.transaction = transaction;
  }

  @Override
  public void afterRollback(TransactionExecution transaction, Throwable failure) {
    Attempt attempt = current.get();
    if (attempt != null && attempt.transaction == transaction && failure == null) attempt.rolledBack = true;
  }

  @Override
  public Object invoke(MethodInvocation invocation) throws Throwable {
    WriteTransaction policy = invocation.getMethod().getAnnotation(WriteTransaction.class);
    if (policy == null || !policy.replayable() || current.get() != null
        || TransactionSynchronizationManager.isActualTransactionActive()
        || !(invocation instanceof ProxyMethodInvocation proxy)) return invocation.proceed();

    for (int number = 1; ; number++) {
      Attempt attempt = new Attempt();
      current.set(attempt);
      try {
        return proxy.invocableClone().proceed();
      } catch (RuntimeException failure) {
        if (number >= MAX_ATTEMPTS || !attempt.rolledBack || failure instanceof BizException
            || !isDeadlock(failure)) throw failure;
        LOG.warn("event=deadlock_retry method={} attempt={}", invocation.getMethod().getName(), number);
        try {
          Thread.sleep(ThreadLocalRandom.current().nextLong(25, 51) << (number - 1));
        } catch (InterruptedException interrupted) {
          Thread.currentThread().interrupt();
          throw failure;
        }
      } finally {
        current.remove();
      }
    }
  }

  private static boolean isDeadlock(Throwable failure) {
    for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
      if (cause instanceof SQLException sql && sql.getErrorCode() == 1213
          && "40001".equals(sql.getSQLState())) return true;
    }
    return false;
  }
}
