package com.xsdq.polaris.infrastructure.transaction;

import com.xsdq.polaris.application.transaction.WriteTransaction;
import org.junit.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;

import java.sql.SQLException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class DeadlockRetryTest {
  private final Manager manager = new Manager();
  private final Operation target = new Operation();

  private Operation proxy() {
    var retry = new DeadlockRetry();
    new TransactionConfiguration().transactionPolicy().customize(manager);
    manager.addListener(retry);
    var source = new AnnotationTransactionAttributeSource();
    source.setEmbeddedValueResolver(new StandardEnvironment()::resolveRequiredPlaceholders);
    var tx = new TransactionInterceptor();
    tx.setTransactionManager(manager);
    tx.setTransactionAttributeSource(source);
    var factory = new ProxyFactory(target);
    factory.addAdvisor(TransactionConfiguration.writeRetryAdvisor(retry));
    factory.addAdvice(tx);
    return (Operation) factory.getProxy();
  }

  @Test
  public void stopsAfterThreeRolledBackAttempts() {
    assertThrows(IllegalStateException.class, proxy()::replayable);
    assertEquals(3, target.attempts);
    assertEquals(3, manager.rollbacks);
  }

  @Test
  public void requiresExplicitOptInAndMatchingDriverError() {
    var proxy = proxy();
    assertThrows(IllegalStateException.class, proxy::ordinary);
    assertEquals(1, target.attempts);
    target.failure = new IllegalStateException(new SQLException("timeout", "HY000", 1205));
    assertThrows(IllegalStateException.class, proxy::replayable);
    assertEquals(2, target.attempts);
  }

  @Test
  public void neverRetriesAnUncertainCommitEvenWithDeadlockInCauseChain() {
    target.failure = null;
    assertThrows(TransactionSystemException.class, proxy()::replayable);
    assertEquals(1, target.attempts);
    assertEquals(0, manager.rollbacks);
  }

  private static SQLException deadlock() {
    return new SQLException("deadlock", "40001", 1213);
  }

  public static class Operation {
    int attempts;
    RuntimeException failure = new IllegalStateException(deadlock());

    @WriteTransaction(replayable = true)
    public void replayable() {
      attempts++;
      if (failure != null) throw failure;
    }

    @WriteTransaction
    public void ordinary() {
      attempts++;
      throw failure;
    }
  }

  private static class Manager extends AbstractPlatformTransactionManager {
    int rollbacks;

    @Override protected Object doGetTransaction() { return new Object(); }
    @Override protected void doBegin(Object tx, TransactionDefinition definition) {
      assertEquals(TransactionDefinition.ISOLATION_READ_COMMITTED, definition.getIsolationLevel());
    }
    @Override protected void doRollback(DefaultTransactionStatus status) { rollbacks++; }
    @Override protected void doCommit(DefaultTransactionStatus status) {
      throw new TransactionSystemException("commit result unknown", deadlock());
    }
  }
}
