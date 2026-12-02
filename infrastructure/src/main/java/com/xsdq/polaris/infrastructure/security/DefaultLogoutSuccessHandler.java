package com.xsdq.polaris.infrastructure.security;

import java.io.IOException;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.infrastructure.web.HttpResponseWriter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;

/**
 * 登出成功处理: 清理服务端会话并返回统一响应.
 *
 * @author XiaoYu
 * @since 2025/12/23 17:22
 */
public class DefaultLogoutSuccessHandler implements LogoutSuccessHandler {

  private final TokenManager tokenManager;
  private final ObjectMapper objectMapper;

  public DefaultLogoutSuccessHandler(TokenManager tokenManager, ObjectMapper objectMapper) {
    this.tokenManager = tokenManager;
    this.objectMapper = objectMapper;
  }

  @Override
  public void onLogoutSuccess(
      HttpServletRequest request, HttpServletResponse response, Authentication authentication)
      throws IOException {
    if (authentication != null && authentication.getPrincipal() instanceof PolarisUserDetails userDetails) {
      tokenManager.removeUserDetails(userDetails);
    }

    HttpResponseWriter.write(response, 200, Response.ok("退出成功"), objectMapper);
  }
}
