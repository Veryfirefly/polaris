package com.xsdq.polaris.infrastructure.repository;

import com.xsdq.polaris.domain.identity.model.resource.*;
import com.xsdq.polaris.domain.identity.model.permission.Permission;
import com.xsdq.polaris.domain.identity.model.permission.PermissionEntity;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.infrastructure.persistence.assembler.MenuAssembler;
import com.xsdq.polaris.infrastructure.persistence.assembler.PermissionAssembler;
import org.junit.Test;
import java.time.LocalDateTime;
import java.util.Set;

import static org.junit.Assert.*;

public class AuthorizationPersistenceTest {
  @Test public void pathAndMetadataSurviveRoundTrip() {
    var api = BackendResource.create(ResourceId.of(5), ResourceId.of(3),
        BackendURI.of("/api/users/{userId}/status", "put"), PermissionId.of(1), "备注", "冻结", LocalDateTime.now());
    api.identify(ResourceName.of("UserStatus"), 4);
    var restored = (BackendResource) MenuAssembler.toDomain(MenuAssembler.toPO(api));
    assertEquals(api.getBackendUri(), restored.getBackendUri());
    assertEquals(api.getName(), restored.getName());
    assertEquals(api.getSort(), restored.getSort());
    assertEquals(api.getCreateTime(), restored.getCreateTime());
    assertEquals(api.getUpdateTime(), restored.getUpdateTime());
  }

  @Test public void newPermissionUsesGeneratedIdAndRestoresDependencies() {
    Permission permission = Permission.create(PermissionId.of(0), "编辑", PermissionEntity.of("user:update"),
        "", LocalDateTime.now());
    var po = PermissionAssembler.toPO(permission);
    assertNull(po.getId());
    po.setId(42L);
    var restored = PermissionAssembler.toDomain(po, Set.of(7L));
    assertEquals(Set.of(PermissionId.of(7)), restored.dependencies());
    assertEquals(permission.getEntity(), restored.getEntity());
  }
}
