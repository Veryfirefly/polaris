package com.xsdq.polaris.infrastructure.security;

import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.domain.model.user.UserId;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SpringOperatorContext implements OperatorContext {
  private final JdbcTemplate database;

  public SpringOperatorContext(JdbcTemplate database) {
    this.database = database;
  }

  @Override
  public UserId currentId() {
    PolarisUserDetails user = (PolarisUserDetails) SecurityContextHolder.getContext()
        .getAuthentication().getPrincipal();
    return UserId.of(user.getId());
  }

  @Override
  public void lockAdministration() {
    database.queryForObject(
        "SELECT id FROM roles WHERE system_admin = 1 AND deleted_at IS NULL FOR UPDATE", Long.class);
  }
}
