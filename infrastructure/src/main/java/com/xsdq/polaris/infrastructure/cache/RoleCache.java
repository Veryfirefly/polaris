package com.xsdq.polaris.infrastructure.cache;

import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.domain.identity.model.resource.ResourceId;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.role.Role;
import com.xsdq.polaris.domain.identity.model.role.RoleEntity;
import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.domain.identity.model.role.RoleStatus;

import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;

/**
 * Redis cache of the {@link Role} entries queried through {@code RoleRepository}, the persistence
 * behind {@link com.xsdq.polaris.infrastructure.repository.decorator.CachingRoleRepository}.
 *
 * <p>Key layout:
 *
 * <ul>
 *   <li>{@code polaris:roles:{roleId}} - hash holding one field per role property (including the
 *       granted permission ids and menu ids).
 * </ul>
 *
 * <p>Role and permission changes evict the affected entries, so the next authorization resolution
 * observes them immediately.
 *
 * @author XiaoYu
 * @since 2026/12/2 22:50
 */
public class RoleCache {

  private static final String ROLES_KEY_PREFIX = "polaris:roles:";

  /** 角色数据变更频率低, TTL仅作兜底, 正确性由写入时的失效操作保证. */
  private static final Duration TIME_TO_LIVE = Duration.ofHours(1);

  private final RedisTemplate<String, Serializable> redisTemplate;
  private final HashOperations<String, String, Serializable> hashOperations;

  public RoleCache(RedisTemplate<String, Serializable> redisTemplate) {
    this.redisTemplate = redisTemplate;
    this.hashOperations = redisTemplate.opsForHash();
  }

  /** Caches the role entry. */
  public void put(Role role) {
    String key = roleKey(role.getRoleId().value());
    hashOperations.putAll(key, toFieldValues(role));
    redisTemplate.expire(key, TIME_TO_LIVE);
  }

  /** Returns the cached role, or empty on a miss. */
  public Optional<Role> find(long roleId) {
    Map<String, Serializable> fields = hashOperations.entries(roleKey(roleId));
    if (fields.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(fromFieldValues(fields));
  }

  /** Returns the cached subset of the requested roles; misses are simply absent. */
  public Map<Long, Role> findCached(Collection<Long> roleIds) {
    Map<Long, Role> cached = new HashMap<>(roleIds.size());
    for (Long roleId : roleIds) {
      find(roleId).ifPresent(role -> cached.put(roleId, role));
    }
    return cached;
  }

  /** Removes the cached role entry. */
  public void evict(long roleId) {
    redisTemplate.delete(roleKey(roleId));
  }

  static Map<String, Serializable> toFieldValues(Role role) {
    Map<String, Serializable> fields = new HashMap<>();
    fields.put("id", role.getRoleId().value());
    fields.put("name", role.getName());
    fields.put("entity", role.getEntity().entity());
    fields.put("description", role.getDescription());
    fields.put("systemAdmin", role.isSystemAdmin());
    fields.put("status", role.getStatus().getValue());
    fields.put(
        "permissionIds",
        new ArrayList<>(role.getPermissionIds().stream().map(PermissionId::value).toList()));
    fields.put(
        "menuIds", new ArrayList<>(role.getMenuIds().stream().map(ResourceId::value).toList()));
    fields.put("createTime", role.getCreateTime().toString());
    fields.put("updateTime", role.getUpdateTime().toString());
    return fields;
  }

  static Role fromFieldValues(Map<String, Serializable> fields) {
    return Role.reconstitute(
        RoleId.of(((Number) fields.get("id")).longValue()),
        (String) fields.get("name"),
        RoleEntity.of((String) fields.get("entity")),
        (String) fields.get("description"),
        RoleStatus.of(((Number) fields.get("status")).shortValue()),
        toPermissionIds(fields.get("permissionIds")),
        toResourceIds(fields.get("menuIds")),
        LocalDateTime.parse((String) fields.get("createTime")),
        LocalDateTime.parse((String) fields.get("updateTime")),
        Boolean.TRUE.equals(fields.get("systemAdmin")));
  }

  private static Set<PermissionId> toPermissionIds(Serializable permissionIds) {
    if (!(permissionIds instanceof Collection<?> ids)) {
      return Set.of();
    }
    return ids.stream()
        .map(id -> PermissionId.of(((Number) id).longValue()))
        .collect(Collectors.toSet());
  }

  private static Set<ResourceId> toResourceIds(Serializable menuIds) {
    if (!(menuIds instanceof Collection<?> ids)) {
      return Set.of();
    }
    return ids.stream()
        .map(id -> ResourceId.of(((Number) id).longValue()))
        .collect(Collectors.toSet());
  }

  private static String roleKey(long roleId) {
    return ROLES_KEY_PREFIX + roleId;
  }
}
