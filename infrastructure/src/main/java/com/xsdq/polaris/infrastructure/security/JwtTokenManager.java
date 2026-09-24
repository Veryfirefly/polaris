package com.xsdq.polaris.infrastructure.security;

import java.io.Serializable;
import java.time.Duration;
import java.util.Collection;
import java.util.List;

import javax.crypto.SecretKey;

import com.xsdq.polaris.domain.model.tenant.TenantId;
import com.xsdq.polaris.infrastructure.security.autoconfigure.PolarisSecurityProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

@Component
public class JwtTokenManager implements TokenManager {

  private static final String ACCESS_TOKEN_PREFIX = "Bearer ";
  private static final String CLAIMS_KEY_OF_TENANT_ID = "tenantId";

  private final Logger log = LoggerFactory.getLogger(getClass());

  private final SecretKey secretKey;
  private final Duration timeToLive;
  private final Duration timeToRefresh;

  private final RedisTemplate<String, Serializable> redisTemplate;

  public JwtTokenManager(PolarisSecurityProperties securityProps,
                         RedisTemplate<String, Serializable> redisTemplate) {
    this.timeToLive = securityProps.getToken().getTimeToLive();
    this.timeToRefresh = securityProps.getToken().getTimeToRefresh();
    this.secretKey = securityProps.getToken().signingKey();
    this.redisTemplate = redisTemplate;
  }

  @SuppressWarnings("unchecked")
  @Override
  public <T extends UserDetails> T getUserDetails(String token) throws JwtException {
    validateJwtToken(token);

    Claims claims = buildJwtParser().parseSignedClaims(token).getPayload();

    long userId = Long.parseLong(claims.getSubject());
    long tenantId = claims.get(CLAIMS_KEY_OF_TENANT_ID, Long.class);

    PolarisUserDetails userDetails = retrieveUserDetailsFromCache(tenantId, userId);

    if (userDetails != null)
      renewalToken(userDetails);

    return (T) userDetails;
  }

  @Override
  public <T extends UserDetails> GeneratedToken createToken(T userDetails) throws JwtException {
    ensurePrincipalNotFoundIfThrowing(userDetails);

    PolarisUserDetails pud = (PolarisUserDetails) userDetails;

    String token = Jwts.builder()
            .subject(pud.getId().toString())
            .claims(
               Jwts.claims()
                   .add(CLAIMS_KEY_OF_TENANT_ID, pud.tenantId())
                   .build()
            )
            .signWith(secretKey)
            .compact();

    pud.setToken(token);

    storeUserDetailsToCache(pud);

    if (log.isDebugEnabled()) {
      log.debug(
          "所属租户'{}-{}'下的用户'{}'创建了jwt token: {}",
              pud.tenantId(),
              pud.tenantId(),
          userDetails.getUsername(),
          token);
    }

    return new GeneratedToken(token, timeToLive.toMillis(), pud.tenantId());
  }

  @Override
  public <T extends UserDetails> Collection<T> listUserDetails(TenantId tenantId) throws JwtException {
    // todo
//    return redisCacheService.mutiGet(TENANT_CACHE_KEY_TEMPLATE.formatted(tenantId.value()));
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
    ensurePrincipalNotFoundIfThrowing(userDetails);

    if ((userDetails instanceof PolarisUserDetails pud)
            && pud.canRenewal(timeToRefresh)) {
      pud.renewal(timeToLive);
      storeUserDetailsToCache(pud);
    }

    return userDetails;
  }

  private JwtParser buildJwtParser() {
    return Jwts.parser()
			  .verifyWith(secretKey)
			  .build();
  }

  private PolarisUserDetails retrieveUserDetailsFromCache(long tenantId, long userId) {
    return (PolarisUserDetails) redisTemplate.opsForValue().get(calculateCacheKey(tenantId, userId));
  }

  private void storeUserDetailsToCache(PolarisUserDetails userDetails) {
    redisTemplate.opsForValue()
            .set(calculateCacheKey(userDetails.tenantId(), userDetails.getId()), userDetails, timeToLive);
  }

  private void ensurePrincipalNotFoundIfThrowing(UserDetails userDetails) {
    if (userDetails == null)
      throw new AuthenticationCredentialsNotFoundException("");
  }

  private void validateJwtToken(String token) {
    if (token == null || token.isBlank())
      throw new AuthenticationCredentialsNotFoundException("");
    if (!token.startsWith(ACCESS_TOKEN_PREFIX))
      throw new IllegalArgumentException("非法的token");
  }

  private static String calculateCacheKey(long tenantId, long userId) {
    return "polaris:%d:user:%d".formatted(tenantId, userId);
  }
}
