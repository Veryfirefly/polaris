package com.xsdq.polaris.infrastructure.repository;

import com.xsdq.polaris.domain.model.resource.*;
import com.xsdq.polaris.domain.model.role.*;
import com.xsdq.polaris.infrastructure.persistence.assembler.MenuAssembler;
import com.xsdq.polaris.infrastructure.persistence.assembler.PermissionAssembler;
import com.xsdq.polaris.infrastructure.repository.cache.AfterCommit;
import org.junit.Test;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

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

  @Test public void rollbackDiscardsEvictionsAndCommitRetries() {
    AtomicInteger attempts = new AtomicInteger();
    TransactionSynchronizationManager.initSynchronization();
    try {
      AfterCommit.run(attempts::incrementAndGet);
      TransactionSynchronizationManager.getSynchronizations().forEach(s -> s.afterCompletion(1));
      assertEquals(0, attempts.get());
    } finally {
      TransactionSynchronizationManager.clearSynchronization();
    }
    TransactionSynchronizationManager.initSynchronization();
    try {
      AfterCommit.run(() -> {
        if (attempts.incrementAndGet() == 1) throw new IllegalStateException("temporary failure");
      });
      assertEquals(0, attempts.get());
      TransactionSynchronizationManager.getSynchronizations().forEach(s -> s.afterCommit());
      assertEquals(2, attempts.get());
    } finally {
      TransactionSynchronizationManager.clearSynchronization();
    }
  }
}
