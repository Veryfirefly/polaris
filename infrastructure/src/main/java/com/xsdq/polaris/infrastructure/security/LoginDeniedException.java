package com.xsdq.polaris.infrastructure.security;

import com.xsdq.polaris.application.identity.policy.LoginRestriction;
import org.springframework.security.authentication.AccountStatusException;

/** 仅用于密码验证通过后的业务拒绝。 */
public final class LoginDeniedException extends AccountStatusException {
  private final LoginRestriction restriction;

  public LoginDeniedException(LoginRestriction restriction) {
    super(restriction.message());
    this.restriction = restriction;
  }

  public LoginRestriction restriction() {
    return restriction;
  }
}
