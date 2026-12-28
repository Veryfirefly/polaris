package com.xsdq.polaris.infrastructure.security;

import java.util.List;
import org.springframework.web.util.ServletRequestPathUtils;
import org.springframework.web.util.pattern.PathPattern;
import java.util.function.Supplier;

import com.xsdq.polaris.application.identity.dto.permission.ApiPermissionDTO;
import com.xsdq.polaris.application.identity.service.AuthorizationAppService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.lang.Nullable;
import org.springframework.security.authentication.AuthenticationTrustResolver;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

import org.springframework.util.CollectionUtils;

/**
 * 基于数据库权限定义的动态授权管理器.
 *
 * <p>匹配规则: 请求命中某个受保护接口(路径+方法)后, 要求当前认证主体拥有该接口所需的权限码;
 * 没有匹配到任何接口定义时默认拒绝(白名单路径由安全配置放行).
 *
 * <p>当前认证主体携带的权限由{@code JwtTokenManager}在每次请求时重新解析,
 * 因此角色权限变更在下一个请求立即生效.
 *
 * @author XiaoYu
 * @since 2026/1/9 11:15
 */
public class DatabaseDecisionAuthorizationManager
    implements AuthorizationManager<RequestAuthorizationContext> {

  private static final Logger log =
      LoggerFactory.getLogger(DatabaseDecisionAuthorizationManager.class);

  private final AuthorizationAppService authorizationAppService;
  private final AuthenticationTrustResolver trustResolver = new AuthenticationTrustResolverImpl();

  public DatabaseDecisionAuthorizationManager(AuthorizationAppService authorizationAppService) {
    this.authorizationAppService = authorizationAppService;
  }

  @Nullable
  @Override
  public AuthorizationDecision check(
      Supplier<Authentication> authenticationSupplier, RequestAuthorizationContext context) {
    Authentication authentication = authenticationSupplier.get();
    if (!trustResolver.isFullyAuthenticated(authentication)) {
      if (log.isDebugEnabled()) {
        log.debug("Authentication is not fully authenticated");
      }

      return new AuthorizationDecision(false);
    }

    List<ApiPermissionDTO> apiPermissions = authorizationAppService.listApiPermissions();
    if (CollectionUtils.isEmpty(apiPermissions)) {
      log.warn("No api permission definitions found.");
      return new AuthorizationDecision(false);
    }

    var request = context.getRequest();
    var path = (ServletRequestPathUtils.hasParsedRequestPath(request)
        ? ServletRequestPathUtils.getParsedRequestPath(request)
        : ServletRequestPathUtils.parseAndCache(request)).pathWithinApplication();
    PathPattern best = null;
    ApiPermissionDTO matched = null;
    for (ApiPermissionDTO rule : apiPermissions) {
      if (!rule.method().equals(request.getMethod())) continue;
      PathPattern pattern = SpringApiPatterns.parse(rule.path());
      if (!pattern.matches(path)) continue;
      int order = best == null ? -1 : PathPattern.SPECIFICITY_COMPARATOR.compare(pattern, best);
      if (order < 0) {
        best = pattern;
        matched = rule;
      } else if (order == 0) {
        matched = null; // 历史数据中同级规则冲突，拒绝访问
      }
    }
    request.setAttribute(ApiPermissionDTO.class.getName(), matched);
    String required = matched == null ? null : matched.permissionCode();
    return new AuthorizationDecision(required != null && hasAuthority(authentication, required));
  }

  private static boolean hasAuthority(Authentication authentication, String permissionCode) {
    for (GrantedAuthority authority : authentication.getAuthorities()) {
      if (permissionCode.equals(authority.getAuthority())) {
        return true;
      }
    }
    return false;
  }
}
