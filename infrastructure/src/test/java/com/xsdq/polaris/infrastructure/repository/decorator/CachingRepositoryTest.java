package com.xsdq.polaris.infrastructure.repository.decorator;

import static org.junit.Assert.*;

import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.domain.identity.model.permission.Permission;
import com.xsdq.polaris.domain.identity.model.permission.PermissionEntity;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.role.Role;
import com.xsdq.polaris.domain.identity.model.role.RoleEntity;
import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.domain.identity.repository.PermissionRepository;
import com.xsdq.polaris.domain.identity.repository.RoleRepository;
import com.xsdq.polaris.infrastructure.cache.PermissionCache;
import com.xsdq.polaris.infrastructure.cache.RoleCache;
import com.xsdq.polaris.infrastructure.mapper.*;
import com.xsdq.polaris.infrastructure.repository.PermissionRepositoryImpl;
import com.xsdq.polaris.infrastructure.repository.RoleRepositoryImpl;
import com.xsdq.polaris.infrastructure.transaction.CleanupOutbox;
import com.xsdq.polaris.infrastructure.transaction.CleanupTask;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.aopalliance.intercept.MethodInterceptor;
import org.junit.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;

public class CachingRepositoryTest {
  private final LocalDateTime now = LocalDateTime.of(2026, 1, 1, 8, 0);
  private final Role role = Role.create(RoleId.of(11), "店员", RoleEntity.of("clerk"), "",
      Set.of(), Set.of(), now);
  private final Permission permission = Permission.create(PermissionId.of(21), "查询",
      PermissionEntity.of("product:read"), "", now);

  @Test
  public void springSelectsDecoratorsAndDelegatesToPersistenceInsideTransactions() {
    try (var context = new AnnotationConfigApplicationContext()) {
      context.register(RoleRepositoryImpl.class, PermissionRepositoryImpl.class, CleanupOutbox.class);
      context.scan(CachingRoleRepository.class.getPackageName());
      // 额外的同类型候选确保装饰器必须明确指定委托对象。
      context.registerBean("otherRoles", RoleRepository.class, () -> unexpected(RoleRepository.class));
      context.registerBean("otherPermissions", PermissionRepository.class, () -> unexpected(PermissionRepository.class));
      context.registerBean(OperatorContext.class, () -> unexpected(OperatorContext.class));
      context.registerBean(RolePermissionRelationMapper.class, () -> unexpected(RolePermissionRelationMapper.class));
      context.registerBean(UserRoleRelationMapper.class, () -> unexpected(UserRoleRelationMapper.class));
      context.registerBean(PermissionDependencyMapper.class, () -> unexpected(PermissionDependencyMapper.class));
      context.registerBean(CleanupTaskMapper.class, () -> unexpected(CleanupTaskMapper.class));
      var reads = new ArrayList<Object>();
      context.registerBean(RoleMapper.class, () -> lookup(RoleMapper.class, reads));
      context.registerBean(PermissionMapper.class, () -> lookup(PermissionMapper.class, reads));
      context.registerBean(RoleCache.class, () -> new RoleCache(new RedisTemplate<>()) {
        @Override public Optional<Role> find(long id) { return Optional.of(role); }
      });
      context.registerBean(PermissionCache.class, () -> new PermissionCache(new RedisTemplate<>()) {
        @Override public Optional<Permission> find(long id) { return Optional.of(permission); }
      });
      context.refresh();

      var roles = context.getBean(RoleRepository.class);
      var permissions = context.getBean(PermissionRepository.class);
      assertSame(context.getBean(CachingRoleRepository.class), roles);
      assertSame(context.getBean(CachingPermissionRepository.class), permissions);
      assertSame(role, roles.findById(role.getRoleId()).orElseThrow());
      assertSame(permission, permissions.findById(permission.getId()).orElseThrow());
      assertTrue(reads.isEmpty());

      TransactionSynchronizationManager.setActualTransactionActive(true);
      try {
        assertTrue(roles.findById(role.getRoleId()).isEmpty());
        assertTrue(permissions.findById(permission.getId()).isEmpty());
        assertEquals(List.of(11L, 21L), reads);
      } finally {
        TransactionSynchronizationManager.setActualTransactionActive(false);
      }
    }
  }

  @Test
  public void writesUseInterfaceDelegatesAndEnqueueCleanupOnlyAfterSuccess() {
    var tasks = new ArrayList<CleanupTask>();
    var outbox = new CleanupOutbox(stub(CleanupTaskMapper.class, call -> {
      assertEquals("enqueue", call.getMethod().getName());
      tasks.add((CleanupTask) call.getArguments()[0]);
      return 1;
    }), event -> {});
    var roles = stub(RoleRepository.class, call -> role.getRoleId());
    var permissions = stub(PermissionRepository.class, call -> {
      if (call.getMethod().getName().equals("remove")) throw new IllegalStateException("删除失败");
      return permission.getId();
    });
    var cachedRoles = new CachingRoleRepository(roles, new RoleCache(new RedisTemplate<>()), outbox);
    var cachedPermissions = new CachingPermissionRepository(
        permissions, new PermissionCache(new RedisTemplate<>()), outbox);

    assertEquals(role.getRoleId(), cachedRoles.save(role));
    assertEquals(permission.getId(), cachedPermissions.save(permission));
    assertThrows(IllegalStateException.class, () -> cachedPermissions.remove(permission));
    assertEquals(List.of(CleanupTask.Kind.ROLE, CleanupTask.Kind.PERMISSION),
        tasks.stream().map(CleanupTask::kind).toList());
    assertEquals(List.of(11L, 21L), tasks.stream().map(CleanupTask::targetId).toList());
  }

  private static <T> T stub(Class<T> type, MethodInterceptor handler) {
    return ProxyFactory.getProxy(type, handler);
  }

  private static <T> T unexpected(Class<T> type) {
    return stub(type, call -> { throw new AssertionError(call.getMethod()); });
  }

  private static <T> T lookup(Class<T> type, List<Object> reads) {
    return stub(type, call -> {
      assertEquals("selectById", call.getMethod().getName());
      reads.add(call.getArguments()[0]);
      return null;
    });
  }
}
