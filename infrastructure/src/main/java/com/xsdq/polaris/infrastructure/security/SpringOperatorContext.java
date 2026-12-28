package com.xsdq.polaris.infrastructure.security;

import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.domain.identity.model.user.UserId;
import com.xsdq.polaris.infrastructure.transaction.AdministrationLock;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SpringOperatorContext implements OperatorContext {
  private final AdministrationLock administrationLock;

  public SpringOperatorContext(AdministrationLock administrationLock) {
    this.administrationLock = administrationLock;
  }

  @Override
  public UserId currentId() {
    PolarisUserDetails user = (PolarisUserDetails) SecurityContextHolder.getContext()
        .getAuthentication().getPrincipal();
    return UserId.of(user.getId());
  }

  @Override
  public void lockAdministration() {
    administrationLock.acquire();
  }
}
