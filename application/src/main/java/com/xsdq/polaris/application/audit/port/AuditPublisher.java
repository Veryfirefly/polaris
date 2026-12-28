package com.xsdq.polaris.application.audit.port;

import com.xsdq.polaris.application.audit.event.AuditEvent;

/** 提交已脱敏的审计事件，异步处理失败不改变业务结果。 */
@FunctionalInterface
public interface AuditPublisher {
  void publish(AuditEvent event);
}
