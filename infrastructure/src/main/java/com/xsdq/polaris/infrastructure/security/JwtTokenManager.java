package com.xsdq.polaris.infrastructure.security;

import java.time.Duration;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import javax.crypto.SecretKey;

import com.xsdq.polaris.application.identity.dto.permission.PermissionDTO;
import com.xsdq.polaris.application.identity.dto.role.RoleDTO;
import com.xsdq.polaris.application.identity.service.PermissionAppService;
import com.xsdq.polaris.application.identity.service.SessionAppService;
import com.xsdq.polaris.domain.identity.model.user.User;
import com.xsdq.polaris.domain.identity.model.user.UserId;
import com.xsdq.polaris.domain.identity.repository.UserRepository;
import com.xsdq.polaris.infrastructure.cache.UserDetailsCache;
import com.xsdq.polaris.infrastructure.security.autoconfigure.PolarisSecurityProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

@Component
public class JwtTokenManager implements TokenManager {

  private final Logger log = LoggerFactory.getLogger(getClass());

  private final SecretKey secretKey;
  private final Duration timeToLive;
  private final Duration timeToRefresh;
  private final UserDetailsCache userDetailsCache;
  private final UserRepository users;
  private final PermissionAppService permissionAppService;
  private final SessionAppService sessions;

  public JwtTokenManager(PolarisSecurityProperties securityProps,
                         UserDetailsCache userDetailsCache,
                         PermissionAppService permissionAppService, UserRepository users,
                         SessionAppService sessions) {
    this.sessions = sessions;
    this.users = users;
    this.timeToLive = securityProps.getToken().getTimeToLive();
    this.timeToRefresh = securityProps.getToken().getTimeToRefresh();
    this.secretKey = securityProps.getToken().signingKey();
    this.userDetailsCache = userDetailsCache;
    this.permissionAppService = permissionAppService;
  }

  @SuppressWarnings("unchecked")
  @Override
  public <T extends UserDetails> T getUserDetails(String token) throws JwtException {
    if (token == null || token.isBlank()) {
      throw new AuthenticationCredentialsNotFoundException("登录凭证已过期, 请重新登录");
    }
    if (!token.startsWith(ACCESS_TOKEN_PREFIX)) {
      throw new IllegalArgumentException("无效凭证");
    }

    // 剥离 "Bearer " 前缀后再解析签名令牌
    String rawToken = token.substring(ACCESS_TOKEN_PREFIX.length());
    if (rawToken.isBlank()) {
      throw new AuthenticationCredentialsNotFoundException("登录凭证已过期, 请重新登录");
    }

    Claims claims = buildJwtParser().parseSignedClaims(rawToken).getPayload();
    long userId = Long.parseLong(claims.getSubject());
    Number version = claims.get("sv", Number.class);
    if (version == null || claims.getId() == null) return null;
    User user = users.findById(UserId.of(userId)).filter(User::isNormal).orElse(null);
    if (user == null || user.getSessionVersion() != version.longValue()) return null;

    PolarisUserDetails userDetails = userDetailsCache.find(userId, version.longValue());
    if (userDetails == null || userDetails.getId() != userId
        || userDetails.getSessionVersion() != version.longValue()
        || !claims.getId().equals(userDetails.getSessionId())) return null;
    userDetails.setToken(rawToken);
    if (!renewIfNeeded(userDetails)) return null;
    Set<RoleDTO> roles = permissionAppService.retrieveEffectiveRoles(user.getRoleIds());
    userDetails.setSystemAdmin(roles.stream().anyMatch(RoleDTO::systemAdmin));
    userDetails.setRoleIds(roles.stream().map(RoleDTO::id).collect(Collectors.toSet()));
    Set<PermissionDTO> permissions = roles.stream().flatMap(role -> role.permissions().stream())
        .collect(Collectors.toSet());

    Set<GrantedAuthority> authorities = new HashSet<>(permissions.size());
    for (PermissionDTO permissionDTO : permissions) {
      authorities.add(new PermissionGrantedAuthority(permissionDTO.name(), permissionDTO.entity()));
    }

    if (log.isDebugEnabled()) {
      log.debug("用户'{}:{}'已加载权限, 共拥有'{}'权限", userDetails.getAccount(), userId, authorities.size());
    }

    userDetails.setAuthorities(authorities);

    return (T) userDetails;
  }

  @Override
  public <T extends UserDetails> GeneratedToken createToken(T userDetails) throws JwtException {
    ensurePrincipalNotFoundIfThrowing(userDetails);

    PolarisUserDetails details = (PolarisUserDetails) userDetails;
    long expected = details.getSessionVersion();
    long version = Math.incrementExact(expected);
    String sessionId = UUID.randomUUID().toString();
    String token = Jwts.builder()
        .subject(details.getId().toString()).id(sessionId).claim("sv", version)
        .signWith(secretKey).compact();

    details.setSessionId(sessionId);
    details.setSessionVersion(version);
    details.setLoginTimeMs(System.currentTimeMillis());
    details.renewal(timeToLive);
    userDetailsCache.prepare(details);
    sessions.login(details.getId(), expected, () -> userDetailsCache.activate(details));
    details.setToken(token);
    return new GeneratedToken(token, timeToLive.toMillis());
  }

  @Override
  public Collection<UserSessionView> listUserSessions() throws JwtException {
    return userDetailsCache.findAll()
            .stream()
            .filter(this::isCurrent)
            .map(UserSessionView::from)
            .distinct()
            .toList();
  }

  @Override
  public <T extends UserDetails> void removeUserDetails(T userDetails) throws JwtException {
    ensurePrincipalNotFoundIfThrowing(userDetails);

    PolarisUserDetails details = (PolarisUserDetails) userDetails;
    sessions.logout(details.getId(), details.getSessionVersion());
  }

  @SuppressWarnings("unchecked")
  @Override
  public <T extends UserDetails> T renewalToken(T userDetails) throws JwtException {
    ensurePrincipalNotFoundIfThrowing(userDetails);

    PolarisUserDetails details = (PolarisUserDetails) userDetails;
    if (!isCurrent(details) || !renewIfNeeded(details)) return null;
    return (T) details;
  }

  private boolean isCurrent(PolarisUserDetails details) {
    return users.findById(UserId.of(details.getId())).filter(User::isNormal)
        .filter(user -> user.getSessionVersion() == details.getSessionVersion()).isPresent();
  }

  private boolean renewIfNeeded(PolarisUserDetails details) {
    if (details.isExpired()) return false;
    if (!details.canRenewal(timeToRefresh)) return true;
    details.renewal(timeToLive);
    return userDetailsCache.renew(details);
  }

  private JwtParser buildJwtParser() {
    return Jwts.parser().verifyWith(secretKey).build();
  }

  private void ensurePrincipalNotFoundIfThrowing(UserDetails userDetails) {
    if (userDetails == null)
      throw new AuthenticationCredentialsNotFoundException("登录凭证已过期, 请重新登录");
  }
}
