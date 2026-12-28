package com.xsdq.polaris.infrastructure.security;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.response.Response;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;

/**
 * 凭证错误统一返回 401，密码正确后的业务拒绝返回 403。
 *
 * @author XiaoYu
 * @since 2026/12/2 23:22
 */
public final class AuthenticationFailures {

  private static final Logger log = LoggerFactory.getLogger(AuthenticationFailures.class);

  private AuthenticationFailures() {
    throw new IllegalStateException("Utility classes are not allowed to be initialized.");
  }

  /**
   * @param httpStatus HTTP 状态码
   * @param body 响应信封
   */
  public record Failure(int httpStatus, Response<String> body) {
  }

  public static Failure toFailure(AuthenticationException exception) {
    return switch (exception) {
      case LoginDeniedException denied -> {
        AuditFacts.failure(denied.restriction().name());
        yield new Failure(403, Response.error(BizCode.ACCESS_DENIED, denied.getMessage()));
      }
      // 密码未通过时不暴露账号是否存在或被冻结。
      case BadCredentialsException badCredentials ->
          new Failure(401, Response.error(BizCode.BAD_CREDENTIALS));
      case DisabledException disabled ->
          new Failure(401, Response.error(BizCode.BAD_CREDENTIALS));
      case AuthenticationServiceException internal -> {
        // 认证过程中的内部故障(如数据库不可用), 记录日志但不向客户端暴露细节.
        log.warn("event=authentication_service_error", internal);
        yield new Failure(500, Response.error(BizCode.SYSTEM_ERROR, "认证服务异常, 请稍后再试"));
      }
      default -> new Failure(401, Response.error(BizCode.UNAUTHORIZED));
    };
  }
}
