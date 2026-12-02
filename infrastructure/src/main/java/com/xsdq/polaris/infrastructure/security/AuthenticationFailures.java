package com.xsdq.polaris.infrastructure.security;

import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.response.Response;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;

/**
 * 认证异常的统一翻译: HTTP 状态码表达传输语义, 信封中的业务码表达具体原因.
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
      // 账号存在性已被隐藏(DaoAuthenticationProvider.hideUserNotFoundExceptions),
      // 统一提示"用户名或密码错误", 避免账号枚举.
      case BadCredentialsException badCredentials ->
          new Failure(401, Response.error(BizCode.BAD_CREDENTIALS));
      case DisabledException disabled ->
          new Failure(401, Response.error(BizCode.USER_FROZEN, disabled.getMessage()));
      case InternalAuthenticationServiceException internal -> {
        // 认证过程中的内部故障(如数据库不可用), 记录日志但不向客户端暴露细节.
        log.warn("An internal authentication service malfunction occurred.", internal);
        yield new Failure(500, Response.error(BizCode.SYSTEM_ERROR, "认证服务异常, 请稍后再试"));
      }
      default -> new Failure(401, Response.error(BizCode.UNAUTHORIZED));
    };
  }
}
