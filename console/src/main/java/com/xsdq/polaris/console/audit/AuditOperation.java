package com.xsdq.polaris.console.audit;

import java.lang.annotation.*;

/** 按命中的 API 菜单标题记录。字段名对嵌套对象同样生效，凭证始终忽略。 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AuditOperation {
  String[] ignore() default {};
  String[] mask() default {};
  String[] keep() default {};
}
