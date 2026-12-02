package com.xsdq.polaris.infrastructure.security;

import java.io.IOException;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.infrastructure.web.HttpResponseWriter;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;

/**
 * Access denied handler: HTTP 403.
 *
 * @author XiaoYu
 * @since 2025/12/23 17:24
 */
public class DefaultAccessDeniedHandler implements AccessDeniedHandler {

  private static final Logger log = LoggerFactory.getLogger(DefaultAccessDeniedHandler.class);

  private final ObjectMapper objectMapper;

  public DefaultAccessDeniedHandler(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  @Override
  public void handle(
      HttpServletRequest request, HttpServletResponse response, AccessDeniedException exception)
      throws IOException, ServletException {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    String username = authentication == null ? "anonymous" : authentication.getName();

    log.warn(
        "Access to the resource '{} {}' has been prohibited for '{}'",
        request.getMethod(),
        request.getRequestURI(),
        username);

    HttpResponseWriter.write(response, 403, Response.error(BizCode.ACCESS_DENIED), objectMapper);
  }
}
