package com.xsdq.polaris.infrastructure.security;

import com.xsdq.polaris.application.identity.command.user.ChangeUserStatusCommand;
import com.xsdq.polaris.application.identity.command.permission.SavePermissionCommand;
import com.xsdq.polaris.application.identity.command.user.UpdateUserCommand;
import com.xsdq.polaris.application.identity.dto.permission.GrantImpactDTO;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.identity.service.ManagementAccess;
import com.xsdq.polaris.application.identity.service.PermissionManagementAppService;
import com.xsdq.polaris.application.identity.service.UserAppService;
import com.xsdq.polaris.domain.identity.model.permission.Permission;
import com.xsdq.polaris.domain.identity.model.permission.PermissionEntity;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.permission.PermissionStatus;
import com.xsdq.polaris.domain.identity.model.role.Role;
import com.xsdq.polaris.domain.identity.model.role.RoleEntity;
import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.domain.identity.model.role.RoleStatus;
import com.xsdq.polaris.domain.identity.model.user.*;
import com.xsdq.polaris.domain.identity.repository.*;
import org.junit.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.BiFunction;

import static org.junit.Assert.*;

/** 使用真实的 Spring 事务拦截器和可回滚的内存仓储，不需要连接开发库。 */
public class AdministrationTransactionTest {
  private static final PermissionId READ = PermissionId.of(1);
  private static final PermissionId WRITE = PermissionId.of(2);
  private static final RoleId ADMIN = RoleId.of(8);
  private final LocalDateTime now = LocalDateTime.now();
  private final Map<PermissionId, String> codes = Map.of(
      READ, "order:query", WRITE, "order:edit", PermissionId.of(3), "system:permission:manage",
      PermissionId.of(4), "system:user:status", PermissionId.of(5), "system:user:delete",
      PermissionId.of(6), "system:user:update");
  private Set<PermissionId> dependencies = Set.of();
  private Set<PermissionId> grants = Set.of(WRITE);
  private boolean failRoleSave;
  private boolean locked;

  private Permission permission(PermissionId id) {
    return Permission.reconstitute(id, codes.get(id), PermissionEntity.of(codes.get(id)), "",
        PermissionStatus.ENABLED, now, now, id.equals(WRITE) ? dependencies : Set.of(), false);
  }

  private Role role(boolean admin) {
    return Role.reconstitute(admin ? ADMIN : RoleId.of(9), admin ? "管理员" : "店员",
        RoleEntity.of(admin ? "admin" : "clerk"), "", RoleStatus.ENABLED,
        admin ? codes.keySet() : grants, Set.of(), now, now, admin);
  }

  @SuppressWarnings("unchecked")
  private static <T> T repository(Class<T> type, BiFunction<String, Object[], Object> handler) {
    return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
        (proxy, method, args) -> handler.apply(method.getName(), args));
  }

  private final PermissionRepository permissions = repository(PermissionRepository.class, (name, args) ->
      switch (name) {
        case "findById" -> Optional.of(permission((PermissionId) args[0]));
        case "findByIds", "findAll" -> codes.keySet().stream().map(this::permission).toList();
        case "save" -> {
          assertTrue(locked);
          Permission updated = (Permission) args[0];
          dependencies = updated.dependencies();
          yield updated.getId();
        }
        default -> throw new AssertionError(name);
      });

  private final RoleRepository roles = repository(RoleRepository.class, (name, args) -> switch (name) {
    case "findByIds" -> List.of(role(true));
    case "findAll" -> List.of(role(true), role(false));
    case "save" -> {
      Role updated = (Role) args[0];
      grants = Set.copyOf(updated.getPermissionIds());
      if (failRoleSave) throw new IllegalStateException("角色保存失败");
      yield updated.getRoleId();
    }
    default -> throw new AssertionError(name);
  });

  private final UserRepository users = repository(UserRepository.class, (name, args) -> switch (name) {
    case "findById" -> Optional.of(User.create(UserId.of(10), "管理员", Account.of("sample01"),
        Password.of("test-only"), null, Set.of(ADMIN), UserStatus.NORMAL, now));
    case "hasOtherActiveMember" -> false;
    default -> throw new AssertionError(name);
  });

  private final ManagementAccess access = new ManagementAccess(new OperatorContext() {
    @Override public UserId currentId() { return UserId.of(10); }
    @Override public void lockAdministration() { locked = true; }
  }, users, roles, permissions);

  private PermissionManagementAppService service() {
    var manager = new AbstractPlatformTransactionManager() {
      private Set<PermissionId> previousLinks;
      private Set<PermissionId> previousGrants;
      @Override protected Object doGetTransaction() { return new Object(); }
      @Override protected void doBegin(Object transaction, TransactionDefinition definition) {
        previousLinks = dependencies;
        previousGrants = grants;
        locked = false;
      }
      @Override protected void doCommit(DefaultTransactionStatus status) {}
      @Override protected void doRollback(DefaultTransactionStatus status) {
        dependencies = previousLinks;
        grants = previousGrants;
      }
    };
    TransactionInterceptor interceptor = new TransactionInterceptor();
    interceptor.setTransactionManager(manager);
    AnnotationTransactionAttributeSource attributes = new AnnotationTransactionAttributeSource();
    attributes.setEmbeddedValueResolver(new StandardEnvironment()::resolveRequiredPlaceholders);
    interceptor.setTransactionAttributeSource(attributes);
    ProxyFactory factory = new ProxyFactory(new PermissionManagementAppService(permissions, null, roles, access));
    factory.addAdvice(interceptor);
    return (PermissionManagementAppService) factory.getProxy();
  }

  private SavePermissionCommand edit(Set<GrantImpactDTO> confirmed) {
    return new SavePermissionCommand("编辑", "order:edit", "", Set.of(1L), confirmed);
  }

  @Test public void requiresExactPreviewAndRetainsGrantsWhenRemovingDependency() {
    var service = service();
    var preview = service.preview(2, edit(null));
    assertEquals(Set.of(new GrantImpactDTO(9, "店员", Set.of(1L), "order:query")), preview);
    assertThrows(IllegalArgumentException.class, () -> service.update(2, edit(Set.of())));
    assertTrue(dependencies.isEmpty());
    service.update(2, edit(preview));
    assertEquals(Set.of(READ), dependencies);
    assertEquals(Set.of(READ, WRITE), grants);
    assertThrows(IllegalArgumentException.class, () -> service.update(2, edit(preview)));
    service.update(2, new SavePermissionCommand("编辑", "order:edit", "", Set.of(), Set.of()));
    assertTrue(dependencies.isEmpty());
    assertEquals(Set.of(READ, WRITE), grants);
  }

  @Test public void rollsBackDefinitionAndGrantsWhenSecondSaveFails() {
    var service = service();
    var preview = service.preview(2, edit(null));
    failRoleSave = true;
    assertThrows(IllegalStateException.class, () -> service.update(2, edit(preview)));
    assertTrue(dependencies.isEmpty());
    assertEquals(Set.of(WRITE), grants);
  }

  @Test public void cannotRemoveFreezeOrDeleteLastAdministrator() {
    UserAppService service = new UserAppService(users, roles, null, id -> fail("不得撤销会话"), access);
    assertThrows(IllegalArgumentException.class,
        () -> service.changeStatus(10, new ChangeUserStatusCommand((short) 0)));
    assertThrows(IllegalArgumentException.class, () -> service.deleteUser(10));
    assertThrows(IllegalArgumentException.class, () -> service.updateUser(10,
        new UpdateUserCommand("管理员", null, null, null, Set.of(9L))));
    assertTrue(locked);
  }
}
