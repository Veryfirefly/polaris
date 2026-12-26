package com.xsdq.polaris.infrastructure.security;

import jakarta.annotation.Nonnull;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.JwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * JWT 认证过滤器: 仅当请求携带凭证时才尝试认证.
 *
 * <p>无凭证时直接放行, 由授权链决定是否需要认证(白名单/401);
 * 凭证非法或过期时清空上下文后放行, 同样交由授权链返回 401.
 *
 * @author XiaoYu
 * @since 2025/12/23 17:21
 */
public class JwtTokenAuthenticationFilter extends OncePerRequestFilter {

  private static final Logger log = LoggerFactory.getLogger(JwtTokenAuthenticationFilter.class);

  private final TokenManager tokenManager;

  public JwtTokenAuthenticationFilter(TokenManager tokenManager) {
    this.tokenManager = tokenManager;
  }

  @Override
  protected void doFilterInternal(
      @Nonnull HttpServletRequest request,
      @Nonnull HttpServletResponse response,
      @Nonnull FilterChain filterChain
  ) throws ServletException, IOException {
    String token = request.getHeader(TokenManager.AUTHORIZATION_HEADER);
    if (token == null || token.isBlank()) {
      filterChain.doFilter(request, response);
      return;
    }

    try {
      PolarisUserDetails userDetails = tokenManager.getUserDetails(token);
      if (userDetails != null && notAuthenticatedWithSecurityContext()) {
        UsernamePasswordAuthenticationToken authenticationToken =
            new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
        authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authenticationToken);
        request.setAttribute(PolarisUserDetails.class.getName(), userDetails);
      }
    } catch (JwtException | IllegalArgumentException | AuthenticationException e) {
      // 凭证非法/已过期: 不作为已认证用户, 交由后面的授权链返回401.
      if (log.isDebugEnabled()) {
        log.debug("Failed to authenticate the access token: {}", e.getMessage());
      }
      SecurityContextHolder.clearContext();
    }

    filterChain.doFilter(request, response);
  }

  private boolean notAuthenticatedWithSecurityContext() {
    return SecurityContextHolder.getContext().getAuthentication() == null;
  }
}
