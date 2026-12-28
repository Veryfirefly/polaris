package com.xsdq.polaris.infrastructure.cache;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Map;

import com.xsdq.polaris.domain.identity.model.permission.Permission;
import com.xsdq.polaris.domain.identity.model.permission.PermissionEntity;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.permission.PermissionStatus;

import org.junit.Test;

public class PermissionCacheTest {

  @Test
  public void fieldValuesRoundTrip() {
    Permission permission = sample();

    Map<String, Serializable> fields = PermissionCache.toFieldValues(permission);
    Permission restored = PermissionCache.fromFieldValues(fields);

    assertEquals(permission.getId(), restored.getId());
    assertEquals(permission.getName(), restored.getName());
    assertEquals(permission.getEntity(), restored.getEntity());
    assertEquals(permission.getDescription(), restored.getDescription());
    assertEquals(permission.getStatus(), restored.getStatus());
    assertEquals(permission.getCreateTime(), restored.getCreateTime());
    assertEquals(permission.getUpdateTime(), restored.getUpdateTime());
  }

  @Test
  public void disabledStatusSurvivesRoundTrip() {
    Permission permission = sample();
    permission.disable();

    Map<String, Serializable> fields = PermissionCache.toFieldValues(permission);
    Permission restored = PermissionCache.fromFieldValues(fields);

    assertEquals(PermissionStatus.DISABLED, restored.getStatus());
    assertFalse(restored.isEnabled());
  }

  private Permission sample() {
    return Permission.create(
        PermissionId.of(101L),
        "用户查询",
        PermissionEntity.of("user:query"),
        "查询用户信息的权限",
        LocalDateTime.of(2026, 1, 1, 8, 0));
  }
}
