package com.xsdq.polaris.infrastructure.security;

import java.io.IOException;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xsdq.polaris.infrastructure.web.HttpResponseWriter;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

/**
 * 未认证请求的处理: HTTP 401 / 500, 响应信封中携带业务码.
 *
 * @author XiaoYu
 * @since 2025/12/23 17:20
 */
public class DefaultAuthenticationEntryPoint implements AuthenticationEntryPoint {

  private final ObjectMapper objectMapper;

  public DefaultAuthenticationEntryPoint(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  @Override
  public void commence(
      HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
      throws IOException, ServletException {
    AuthenticationFailures.Failure failure = AuthenticationFailures.toFailure(exception);
    HttpResponseWriter.write(response, failure.httpStatus(), failure.body(), objectMapper);
  }
}
