package com.xsdq.polaris.application.transaction;

import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class,
    timeoutString = "${polaris.transaction.write-timeout-seconds:10}")
public @interface WriteTransaction {
  /** 仅允许无不可回滚副作用、能够重新加载业务状态的用例显式开启死锁重试。 */
  boolean replayable() default false;
}
