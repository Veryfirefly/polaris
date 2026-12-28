package com.xsdq.polaris.infrastructure.cache;

import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.xsdq.polaris.domain.identity.model.permission.Permission;
import com.xsdq.polaris.domain.identity.model.permission.PermissionEntity;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.permission.PermissionStatus;

import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;

/**
 * Redis cache of the fine-grained {@link Permission} entries queried through {@code
 * PermissionRepository}, the persistence behind {@link
 * com.xsdq.polaris.infrastructure.repository.decorator.CachingPermissionRepository}.
 *
 * <p>Key layout:
 *
 * <ul>
 *   <li>{@code polaris:permissions:{permissionId}} - hash holding one field per permission
 *       property;
 *   <li>{@code polaris:permissions:codes} - hash index mapping permission entity (code) to id;
 *   <li>{@code polaris:permissions:all} - id list of every cached permission, backing {@code
 *       findAll}.
 * </ul>
 *
 * <p>Permission data changes rarely; the TTL is only a safety net, correctness comes from eviction
 * on write. A partially cached result is treated as a miss and rebuilt from the delegate.
 *
 * @author XiaoYu
 * @since 2026/11/14 20:50
 */
public class PermissionCache {

  private static final String PERMISSIONS_KEY_PREFIX = "polaris:permissions:";
  private static final String CODES_INDEX_KEY = PERMISSIONS_KEY_PREFIX + "codes";
  private static final String ALL_KEY = PERMISSIONS_KEY_PREFIX + "all";

  /** 权限数据极少变更, TTL仅作兜底, 正确性由写入时的失效操作保证. */
  private static final Duration TIME_TO_LIVE = Duration.ofHours(1);

  private final RedisTemplate<String, Serializable> redisTemplate;
  private final HashOperations<String, String, Serializable> hashOperations;

  public PermissionCache(RedisTemplate<String, Serializable> redisTemplate) {
    this.redisTemplate = redisTemplate;
    this.hashOperations = redisTemplate.opsForHash();
  }

  /** Caches the permission and indexes it by code. */
  public void put(Permission permission) {
    String key = permissionKey(permission.getId().value());
    hashOperations.putAll(key, toFieldValues(permission));
    redisTemplate.expire(key, TIME_TO_LIVE);
    hashOperations.put(CODES_INDEX_KEY, permission.getEntity().entity(), permission.getId().value());
  }

  /** Caches every permission and rebuilds the all-id index. */
  public void putAll(Collection<Permission> permissions) {
    List<Long> permissionIds = new ArrayList<>(permissions.size());
    for (Permission permission : permissions) {
      put(permission);
      permissionIds.add(permission.getId().value());
    }
    redisTemplate.opsForValue().set(ALL_KEY, (Serializable) permissionIds, TIME_TO_LIVE);
  }

  /** Returns the cached permission, or empty on a miss. */
  public Optional<Permission> find(long permissionId) {
    Map<String, Serializable> fields = hashOperations.entries(permissionKey(permissionId));
    if (fields.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(fromFieldValues(fields));
  }

  /** Returns the cached permission by code, or empty on a miss. */
  public Optional<Permission> findByCode(PermissionEntity code) {
    Serializable cachedId = hashOperations.get(CODES_INDEX_KEY, code.entity());
    if (!(cachedId instanceof Number permissionId)) {
      return Optional.empty();
    }
    return find(permissionId.longValue());
  }

  /** Returns the cached subset of the requested permissions; misses are simply absent. */
  public Map<Long, Permission> findCached(Collection<Long> permissionIds) {
    Map<Long, Permission> cached = new HashMap<>(permissionIds.size());
    for (Long permissionId : permissionIds) {
      find(permissionId).ifPresent(permission -> cached.put(permissionId, permission));
    }
    return cached;
  }

  /** Returns every cached permission, or empty when the cache cannot answer completely. */
  public Optional<List<Permission>> findAll() {
    Serializable cachedIds = redisTemplate.opsForValue().get(ALL_KEY);
    if (!(cachedIds instanceof List<?> permissionIds)) {
      return Optional.empty();
    }

    List<Permission> permissions = new ArrayList<>(permissionIds.size());
    for (Object permissionId : permissionIds) {
      Permission permission = find(((Number) permissionId).longValue()).orElse(null);
      if (permission == null) {
        // 索引存在但条目缺失, 整体视为未命中.
        return Optional.empty();
      }
      permissions.add(permission);
    }
    return Optional.of(permissions);
  }

  /** Removes the cached permission, its code index entry and the all-id index. */
  public void evict(long permissionId) {
    find(permissionId).ifPresent(
        permission -> hashOperations.delete(CODES_INDEX_KEY, permission.getEntity().entity()));
    redisTemplate.delete(permissionKey(permissionId));
    redisTemplate.delete(ALL_KEY);
  }

  static Map<String, Serializable> toFieldValues(Permission permission) {
    Map<String, Serializable> fields = new HashMap<>();
    fields.put("id", permission.getId().value());
    fields.put("name", permission.getName());
    fields.put("entity", permission.getEntity().entity());
    fields.put("description", permission.getDescription());
    fields.put("builtin", permission.isBuiltin());
    fields.put("dependencies", new ArrayList<>(permission.dependencies().stream().map(PermissionId::value).toList()));
    fields.put("status", permission.getStatus().getStatus());
    fields.put("createTime", permission.getCreateTime().toString());
    fields.put("updateTime", permission.getUpdateTime().toString());
    return fields;
  }

  static Permission fromFieldValues(Map<String, Serializable> fields) {
    return Permission.reconstitute(
        PermissionId.of(((Number) fields.get("id")).longValue()),
        (String) fields.get("name"),
        PermissionEntity.of((String) fields.get("entity")),
        (String) fields.get("description"),
        PermissionStatus.of(((Number) fields.get("status")).shortValue()),
        LocalDateTime.parse((String) fields.get("createTime")),
        LocalDateTime.parse((String) fields.get("updateTime")),
        fields.get("dependencies") instanceof Collection<?> ids
            ? ids.stream().map(id -> PermissionId.of(((Number) id).longValue()))
                .collect(java.util.stream.Collectors.toSet()) : java.util.Set.of(),
        Boolean.TRUE.equals(fields.get("builtin")));
  }

  private static String permissionKey(long permissionId) {
    return PERMISSIONS_KEY_PREFIX + permissionId;
  }
}
