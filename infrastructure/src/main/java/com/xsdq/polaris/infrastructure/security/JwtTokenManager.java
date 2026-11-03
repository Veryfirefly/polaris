package com.xsdq.polaris.infrastructure.security;

import java.io.Serializable;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.crypto.SecretKey;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xsdq.polaris.application.dto.PermissionDTO;
import com.xsdq.polaris.application.query.RetrievePermissionQuery;
import com.xsdq.polaris.application.service.PermissionAppService;
import com.xsdq.polaris.domain.model.tenant.TenantId;
import com.xsdq.polaris.infrastructure.security.autoconfigure.PolarisSecurityProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

@Component
public class JwtTokenManager implements TokenManager {

  private static final String ACCESS_TOKEN_PREFIX = "Bearer ";
  private static final String USER_TOKEN_CACHE_KEY = "polaris:users:token";

  private final Logger log = LoggerFactory.getLogger(getClass());

  private final SecretKey secretKey;
  private final Duration timeToLive;
  private final Duration timeToRefresh;
  private final ObjectMapper objectMapper;

  // polaris:users:{userId} -> userDetails
  // polaris:users:token ->(hash) key{userId} : token
  // polaris:roles:{roleId} -> role info
  // polaris:permissions:{permissionId} -> permission info

  @Deprecated
  private final RedisTemplate<String, Serializable> redisTemplate;
  private final HashOperations<String, String, Serializable> hashOperations;
  private final PermissionAppService permissionAppService;

  public JwtTokenManager(PolarisSecurityProperties securityProps,
                         RedisTemplate<String, Serializable> redisTemplate,
                         ObjectMapper objectMapper,
                         PermissionAppService permissionAppService) {
    this.timeToLive = securityProps.getToken().getTimeToLive();
    this.timeToRefresh = securityProps.getToken().getTimeToRefresh();
    this.secretKey = securityProps.getToken().signingKey();
    this.redisTemplate = redisTemplate;
    this.objectMapper = objectMapper;
    this.hashOperations = redisTemplate.opsForHash();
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

    Claims claims = buildJwtParser().parseSignedClaims(token).getPayload();
    long userId = Long.parseLong(claims.getSubject());
    PolarisUserDetails userDetails = retrieveUserDetailsFromCache(userId);

    if (userDetails == null) {
      // 给定的token未获取到UserDetails时, 则代表登录状态已过期.
      // 则不需要任何处理也不需要日志记录, 返回null让后续安全处理器执行.
      return null;
    }

    if (userDetails.canRenewal(timeToRefresh)) {
      userDetails.renewal(timeToLive);
      long newExpireTimeMs = userDetails.getExpireTimeMs();
      hashOperations.put(buildUsersCacheKey(userId), "expireTimeMs", newExpireTimeMs);

      if (log.isDebugEnabled()) {
        log.debug("用户'{}:{}'登录凭证(token)过期时间已续期至'{}'", userDetails.getAccount(), userId, Instant.ofEpochMilli(newExpireTimeMs));
      }
    }

    if (userDetails.shouldLoadAuthorities()) {
      Set<PermissionDTO> permissions = permissionAppService.retrieveEffectivePermissions(
              RetrievePermissionQuery.create(userDetails.getRoleIds()));

      Set<GrantedAuthority> authorities = new HashSet<>(permissions.size());
      for (PermissionDTO permissionDTO : permissions) {
        authorities.add(new PermissionGrantedAuthority(permissionDTO.name(), permissionDTO.entity()));
      }

      if (log.isDebugEnabled()) {
        log.debug("已加载用户权限, 用户'{}:{}'共拥有'{}'权限: {}", userDetails.getAccount(), userId, authorities.size(), authorities);
      }

      userDetails.setAuthorities(authorities);
    }

    return (T) userDetails;
  }

  @Override
  public <T extends UserDetails> GeneratedToken createToken(T userDetails) throws JwtException {
    ensurePrincipalNotFoundIfThrowing(userDetails);

    PolarisUserDetails pud = (PolarisUserDetails) userDetails;

    String token = Jwts.builder()
            .subject(pud.getId().toString())
            .signWith(secretKey)
            .compact();

    pud.setToken(token);

    storeUserDetailsToCache(pud);

    return new GeneratedToken(token, timeToLive.toMillis());
  }

  @Override
  public <T extends UserDetails> Collection<T> listUserDetails(TenantId tenantId) throws JwtException {
    // todo
    return List.of();
  }

  @Override
  public <T extends UserDetails> void removeUserDetails(T userDetails) throws JwtException {
    ensurePrincipalNotFoundIfThrowing(userDetails);

    PolarisUserDetails details = (PolarisUserDetails) userDetails;

//    redisTemplate.delete("polaris:%d:user:%s".formatted(details.tenantId(), details.getUser().getId().toString()));
  }

  @Override
  public <T extends UserDetails> T renewalToken(T userDetails) throws JwtException {
    throw new UnsupportedOperationException();
  }

  private JwtParser buildJwtParser() {
    return Jwts.parser()
			  .verifyWith(secretKey)
			  .build();
  }

  private PolarisUserDetails retrieveUserDetailsFromCache(long userId) {
    Map<String, Serializable> hashValues = hashOperations.entries(buildUsersCacheKey(userId));
    if (hashValues.isEmpty()) {
      // 通过不存在的key从redis取出来的Map永远不会为null, 所以需要对该Map的元素判空.
      // 只有当Map不为空时, 才能生成UserDetails对象.
      return null;
    }
    return objectMapper.convertValue(hashValues, PolarisUserDetails.class);
  }

  private void storeUserDetailsToCache(PolarisUserDetails userDetails) {
    redisTemplate.opsForValue()
            .set(buildUsersCacheKey(userDetails.getId()), userDetails, timeToLive);
  }

  private void ensurePrincipalNotFoundIfThrowing(UserDetails userDetails) {
    if (userDetails == null)
      throw new AuthenticationCredentialsNotFoundException("登录凭证已过期, 请重新登录");
  }

  private static String buildUsersCacheKey(long userId) {
    return "polaris:users:" + userId;
  }

  private static String buildRolesCacheKey(long roleId) {
    return "polaris:roles:" + roleId;
  }
}
