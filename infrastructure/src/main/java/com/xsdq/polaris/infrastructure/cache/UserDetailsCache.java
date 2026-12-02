package com.xsdq.polaris.infrastructure.cache;

import java.io.Serializable;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xsdq.polaris.infrastructure.security.PolarisUserDetails;

import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;

/**
 * Redis cache for the login sessions of {@link PolarisUserDetails}, the persistence behind {@code
 * TokenManager}.
 *
 * <p>Key layout:
 *
 * <ul>
 *   <li>{@code polaris:users:{userId}} - hash holding one field per {@link PolarisUserDetails}
 *       property, alive for the login session TTL;
 *   <li>{@code polaris:users:token} - hash index mapping {@code userId} to the access token of the
 *       live session.
 * </ul>
 *
 * <p>Details are stored field-by-field (a hash instead of one serialized value) so session state
 * such as {@code expireTimeMs} can be refreshed without rewriting the whole entry. The password is
 * never persisted: {@code @JsonIgnore} on {@link PolarisUserDetails} keeps it out of the field map.
 *
 * @author XiaoYu
 * @since 2026/11/14 20:30
 */
public class UserDetailsCache {

  private static final String USERS_KEY_PREFIX = "polaris:users:";
  private static final String TOKEN_INDEX_KEY = USERS_KEY_PREFIX + "token";
  private static final String EXPIRE_TIME_FIELD = "expireTimeMs";

  private final RedisTemplate<String, Serializable> redisTemplate;
  private final HashOperations<String, String, Serializable> hashOperations;
  private final ObjectMapper objectMapper;

  public UserDetailsCache(
      RedisTemplate<String, Serializable> redisTemplate, ObjectMapper objectMapper) {
    this.redisTemplate = redisTemplate;
    this.hashOperations = redisTemplate.opsForHash();
    this.objectMapper = objectMapper;
  }

  /**
   * Stores (or replaces) the login session of the user and registers its access token.
   *
   * @param userDetails logged-in credential information
   * @param timeToLive session TTL, refreshed on every renewal
   */
  public void save(PolarisUserDetails userDetails, Duration timeToLive) {
    String key = usersKey(userDetails.getId());
    hashOperations.putAll(key, toFieldValues(userDetails, objectMapper));
    redisTemplate.expire(key, timeToLive);
    hashOperations.put(
        TOKEN_INDEX_KEY, String.valueOf(userDetails.getId()), userDetails.getToken());
  }

  /**
   * Returns the cached credential information of the user, or {@code null} when the user has no
   * live session.
   */
  public PolarisUserDetails find(long userId) {
    Map<String, Serializable> fields = hashOperations.entries(usersKey(userId));
    if (fields.isEmpty()) {
      // 通过不存在的key从redis取出来的Map永远不会为null, 所以需要对该Map的元素判空.
      // 只有当Map不为空时, 才能生成UserDetails对象.
      return null;
    }
    return fromFieldValues(fields, objectMapper);
  }

  /**
   * Refreshes the session expiry timestamp and the TTL of the cached entry.
   *
   * @param userId user id
   * @param expireTimeMs new expiry timestamp in epoch milliseconds
   * @param timeToLive new TTL of the cached entry
   */
  public void updateExpireTime(long userId, long expireTimeMs, Duration timeToLive) {
    String key = usersKey(userId);
    hashOperations.put(key, EXPIRE_TIME_FIELD, expireTimeMs);
    redisTemplate.expire(key, timeToLive);
  }

  /** Removes the login session of the user together with its token index entry. */
  public void evict(long userId) {
    redisTemplate.delete(usersKey(userId));
    hashOperations.delete(TOKEN_INDEX_KEY, String.valueOf(userId));
  }

  /**
   * Returns the credential information of every live session. Index entries whose session is gone
   * are pruned on the way.
   */
  public Collection<PolarisUserDetails> findAll() {
    Map<String, Serializable> tokenIndex = hashOperations.entries(TOKEN_INDEX_KEY);
    if (tokenIndex.isEmpty()) {
      return List.of();
    }

    List<PolarisUserDetails> sessions = new ArrayList<>(tokenIndex.size());
    for (String userId : tokenIndex.keySet()) {
      PolarisUserDetails details = find(Long.parseLong(userId));
      if (details == null) {
        // 会话已过期或已被移除, 顺手清理残留的索引.
        hashOperations.delete(TOKEN_INDEX_KEY, userId);
        continue;
      }
      sessions.add(details);
    }
    return sessions;
  }

  static Map<String, Serializable> toFieldValues(
      PolarisUserDetails userDetails, ObjectMapper objectMapper) {
    Map<String, Object> properties = objectMapper.convertValue(userDetails, Map.class);
    // 权限不落会话: 每次请求都重新解析, 保证角色权限变更零延迟生效.
    properties.remove("authorities");

    Map<String, Serializable> fields = new HashMap<>(properties.size());
    properties.forEach((name, value) -> fields.put(name, (Serializable) value));
    return fields;
  }

  static PolarisUserDetails fromFieldValues(
      Map<String, Serializable> fields, ObjectMapper objectMapper) {
    return objectMapper.convertValue(fields, PolarisUserDetails.class);
  }

  private static String usersKey(long userId) {
    return USERS_KEY_PREFIX + userId;
  }
}
