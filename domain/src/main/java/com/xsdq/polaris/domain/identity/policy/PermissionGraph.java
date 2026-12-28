package com.xsdq.polaris.domain.identity.policy;

import com.xsdq.polaris.domain.identity.model.permission.Permission;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.role.Role;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 一个事务内的权限定义快照。依赖闭包只用于校验和补齐，不隐式授予。 */
public final class PermissionGraph {
  private final Map<PermissionId, Permission> definitions;
  private final Map<PermissionId, Set<PermissionId>> closure = new HashMap<>();

  public PermissionGraph(Collection<Permission> permissions) {
    definitions = permissions.stream().collect(Collectors.toMap(Permission::getId, Function.identity()));
    for (PermissionId id : definitions.keySet()) resolve(id, new HashSet<>());
  }

  private Set<PermissionId> resolve(PermissionId id, Set<PermissionId> visiting) {
    if (closure.containsKey(id)) return closure.get(id);
    Permission permission = definitions.get(id);
    if (permission == null) throw new IllegalArgumentException("依赖权限不存在");
    if (!visiting.add(id)) throw new IllegalArgumentException("权限存在循环依赖: " + permission.getName());
    Set<PermissionId> required = new HashSet<>(permission.dependencies());
    for (PermissionId dependency : permission.dependencies()) {
      required.addAll(resolve(dependency, visiting));
    }
    visiting.remove(id);
    closure.put(id, Set.copyOf(required));
    return required;
  }

  public Set<PermissionId> missing(Set<PermissionId> granted) {
    Set<PermissionId> result = new HashSet<>();
    for (PermissionId id : granted) {
      if (!definitions.containsKey(id)) throw new IllegalArgumentException("权限不存在或已删除");
      result.addAll(closure.get(id));
    }
    result.removeAll(granted);
    return result;
  }

  public void validate(Role role, Set<PermissionId> target) {
    Set<PermissionId> missing = missing(target);
    if (!missing.isEmpty()) throw new IllegalArgumentException("缺少依赖权限: " + names(missing));
    for (Permission permission : definitions.values()) {
      if (role.isSystemAdmin() && permission.isBuiltin() && !target.contains(permission.getId()))
        throw new IllegalArgumentException("不能移除系统管理员的核心权限");
      if (!permission.isEnabled() && target.contains(permission.getId()) && !role.hasPermission(permission.getId()))
        throw new IllegalArgumentException("禁止分配已禁用的权限");
    }
  }

  public String names(Set<PermissionId> ids) {
    return ids.stream().map(id -> definitions.get(id).getName()).sorted().collect(Collectors.joining("、"));
  }
}
