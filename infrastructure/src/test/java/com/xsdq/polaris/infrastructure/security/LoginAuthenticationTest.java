package com.xsdq.polaris.infrastructure.security;

import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.infrastructure.security.config.SpringSecurityConfig;
import org.junit.Test;
import org.springframework.security.authentication.AccountExpiredException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.Assert.*;

public class LoginAuthenticationTest {
  private final SpringSecurityConfig security = new SpringSecurityConfig();
  private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);

  @Test
  public void lookupFailureRemainsAnInternalErrorWithoutExposingItsCause() {
    var provider = security.loginProvider(name -> {
      throw new IllegalStateException("user store unavailable");
    }, encoder);
    var error = assertThrows(InternalAuthenticationServiceException.class,
        () -> provider.authenticate(UsernamePasswordAuthenticationToken.unauthenticated("test", "wrong")));
    var result = AuthenticationFailures.toFailure(error);
    assertEquals(500, result.httpStatus());
    assertEquals(BizCode.SYSTEM_ERROR.getValue(), result.body().getCode());
    assertEquals("认证服务异常, 请稍后再试", result.body().getMessage());
    assertNull(result.body().getData());
  }

  @Test
  public void standardAccountChecksStillRunAfterThePasswordMatches() {
    var user = User.withUsername("test").password(encoder.encode("valid")).authorities("read");
    var locked = user.accountLocked(true).build();
    var expired = user.accountLocked(false).accountExpired(true).build();
    var stale = user.accountExpired(false).credentialsExpired(true).build();
    var valid = UsernamePasswordAuthenticationToken.unauthenticated("test", "valid");
    var invalid = UsernamePasswordAuthenticationToken.unauthenticated("test", "invalid");
    var provider = security.loginProvider(name -> locked, encoder);
    assertThrows(BadCredentialsException.class, () -> provider.authenticate(invalid));
    assertThrows(LockedException.class, () -> provider.authenticate(valid));
    assertThrows(AccountExpiredException.class,
        () -> security.loginProvider(name -> expired, encoder).authenticate(valid));
    assertThrows(CredentialsExpiredException.class,
        () -> security.loginProvider(name -> stale, encoder).authenticate(valid));
  }
}
