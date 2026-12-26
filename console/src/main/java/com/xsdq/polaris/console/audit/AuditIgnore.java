package com.xsdq.polaris.console.audit;

import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AuditIgnore {
  String value();
}
