package com.xsdq.polaris.infrastructure.transaction;

import com.xsdq.polaris.application.transaction.WriteTransaction;
import org.springframework.aop.Advisor;
import org.springframework.aop.support.DefaultPointcutAdvisor;
import org.springframework.aop.support.annotation.AnnotationMatchingPointcut;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.autoconfigure.transaction.TransactionManagerCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;
import org.springframework.core.Ordered;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
public class TransactionConfiguration {
  // Spring Boot 会将 TransactionExecutionListener Bean 注册到事务管理器。
  @Bean
  @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
  static DeadlockRetry deadlockRetry() {
    return new DeadlockRetry();
  }

  @Bean
  @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
  static Advisor writeRetryAdvisor(DeadlockRetry retry) {
    var advisor = new DefaultPointcutAdvisor(
        AnnotationMatchingPointcut.forMethodAnnotation(WriteTransaction.class), retry);
    advisor.setOrder(Ordered.LOWEST_PRECEDENCE - 1);
    return advisor;
  }

  @Bean
  TransactionManagerCustomizer<AbstractPlatformTransactionManager> transactionPolicy() {
    return manager -> {
      manager.setValidateExistingTransaction(true);
      manager.setNestedTransactionAllowed(false);
    };
  }
}
