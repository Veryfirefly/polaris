package com.xsdq.polaris.infrastructure.cache;

import static org.junit.Assert.assertEquals;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.xsdq.polaris.domain.identity.model.resource.ResourceId;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.role.Role;
import com.xsdq.polaris.domain.identity.model.role.RoleEntity;
import com.xsdq.polaris.domain.identity.model.role.RoleId;

import org.junit.Test;

public class RoleCacheTest {

  @Test
  public void fieldValuesRoundTrip() {
    Role role = sample();

    Map<String, Serializable> fields = RoleCache.toFieldValues(role);
    Role restored = RoleCache.fromFieldValues(fields);

    assertEquals(role.getRoleId(), restored.getRoleId());
    assertEquals(role.getName(), restored.getName());
    assertEquals(role.getEntity(), restored.getEntity());
    assertEquals(role.getDescription(), restored.getDescription());
    assertEquals(role.getStatus(), restored.getStatus());
    assertEquals(role.getPermissionIds(), restored.getPermissionIds());
    assertEquals(role.getMenuIds(), restored.getMenuIds());
    assertEquals(role.getCreateTime(), restored.getCreateTime());
    assertEquals(role.getUpdateTime(), restored.getUpdateTime());
  }

  private Role sample() {
    Set<PermissionId> permissionIds = new HashSet<>();
    permissionIds.add(PermissionId.of(101L));
    permissionIds.add(PermissionId.of(102L));

    Set<ResourceId> menuIds = new HashSet<>();
    menuIds.add(ResourceId.of(201L));

    return Role.create(
        RoleId.of(11L),
        "系统管理员",
        RoleEntity.of("admin"),
        "拥有全部权限的角色",
        permissionIds,
        menuIds,
        LocalDateTime.of(2026, 1, 1, 8, 0));
  }
}
