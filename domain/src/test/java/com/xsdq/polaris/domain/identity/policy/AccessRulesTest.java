package com.xsdq.polaris.domain.identity.policy;

import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.domain.identity.model.resource.*;
import com.xsdq.polaris.domain.identity.model.permission.Permission;
import com.xsdq.polaris.domain.identity.model.permission.PermissionEntity;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.permission.PermissionStatus;
import com.xsdq.polaris.domain.identity.model.role.Role;
import com.xsdq.polaris.domain.identity.model.role.RoleEntity;
import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.domain.identity.model.role.RoleStatus;
import com.xsdq.polaris.domain.identity.model.user.UserId;
import org.junit.Test;

import java.time.LocalDateTime;
import java.util.*;
import static org.junit.Assert.*;

public class AccessRulesTest {
  private final LocalDateTime now = LocalDateTime.now();
  private final PermissionId read = PermissionId.of(1);
  private final PermissionId edit = PermissionId.of(2);
  private final PermissionId manage = PermissionId.of(3);

  private Permission permission(PermissionId id, PermissionId... required) {
    String code = "action" + id.value();
    Permission p = Permission.create(id, code, PermissionEntity.of(code), "", now);
    p.define(code, p.getEntity(), "", Set.of(required));
    return p;
  }

  private Role role(boolean admin) {
    return Role.reconstitute(RoleId.of(1), "运营", RoleEntity.of("ops"), "", RoleStatus.ENABLED,
        Set.of(read, edit), Set.of(), now, now, admin);
  }

  @Test public void resolvesTransitiveDependenciesAndRejectsIncompleteGrants() {
    PermissionGraph graph = new PermissionGraph(List.of(
        permission(read), permission(edit, read), permission(manage, edit)));
    assertEquals(Set.of(read, edit), graph.missing(Set.of(manage)));
    assertThrows(IllegalArgumentException.class, () -> graph.validate(role(false), Set.of(manage, edit)));
    graph.validate(role(false), Set.of(read, edit, manage));
  }

  @Test public void rejectsCyclesMissingNodesAndSelfReferences() {
    assertThrows(IllegalArgumentException.class, () -> new PermissionGraph(List.of(
        permission(read, manage), permission(edit, read), permission(manage, edit))));
    assertThrows(IllegalArgumentException.class, () -> new PermissionGraph(List.of(permission(read, edit))));
    assertThrows(IllegalArgumentException.class, () -> permission(read, read));
  }

  @Test public void preservesReadOnlyGrantsAndPreventsElevation() {
    ManagementScope operator = new ManagementScope(UserId.of(7), false, Set.of(read, manage));
    Role higher = role(false);
    assertFalse(operator.manages(higher));
    operator.checkGrants(higher, Set.of(read, edit, manage));
    assertThrows(BizException.class, () -> operator.checkGrants(higher, Set.of(read)));
    assertThrows(BizException.class, () -> operator.checkGrants(role(true), Set.of(read, edit)));
    assertThrows(BizException.class, () -> operator.checkRoles(
        UserId.of(8), Set.of(), Set.of(higher.getRoleId()), List.of(higher)));
    assertThrows(BizException.class, () -> operator.checkRoles(
        UserId.of(7), Set.of(higher.getRoleId()), Set.of(), List.of(higher)));
    operator.checkRoles(UserId.of(8), Set.of(higher.getRoleId()), Set.of(higher.getRoleId()), List.of(higher));
  }

  @Test public void protectsAdministratorAndCoreGrants() {
    Role admin = role(true);
    assertThrows(IllegalArgumentException.class, admin::disable);
    assertThrows(IllegalArgumentException.class, admin::requireRemovable);
    Permission core = Permission.reconstitute(read, "核心", PermissionEntity.of("system:role:query"), "",
        PermissionStatus.ENABLED, now, now, Set.of(), true);
    PermissionGraph graph = new PermissionGraph(List.of(core, permission(edit)));
    assertThrows(IllegalArgumentException.class, () -> graph.validate(admin, Set.of(edit)));
    assertThrows(UnsupportedOperationException.class, () -> admin.getPermissionIds().clear());
  }

  private FrontendResource directory(long id, long parent) {
    FrontendResource node = FrontendResource.createDirectory(ResourceId.of(id), ResourceName.of("Root" + id),
        FrontendURI.create("/root" + id), "", 1, "", "目录", false, "", now);
    node.changeParentId(ResourceId.of(parent));
    return node;
  }

  @Test public void externalLinksRequireAnExplicitGrantAndCannotHaveChildren() {
    var folder = directory(1, 0);
    var link = FrontendResource.createExternalLink(ResourceId.of(2), folder.getId(), ResourceName.of("Docs"),
        FrontendURI.create("https://example.org/help"), read, 2, "link", "帮助", false, "", now);
    var tree = new ResourceTree(List.of(folder, link));
    tree.validate(link);
    assertTrue(tree.visible(Set.of(edit)).isEmpty());
    assertEquals(List.of(folder, link), tree.visible(Set.of(read)));
    assertEquals("_blank", link.getTarget());
    var api = BackendResource.create(ResourceId.of(3), link.getId(), BackendURI.of("/api/test", "GET"),
        edit, "", "接口", now);
    assertThrows(IllegalArgumentException.class, () -> tree.validate(api));
    link.changeExternalLink(FrontendURI.create("https://example.org/guide"), edit);
    assertTrue(tree.visible(Set.of(read)).isEmpty());
    link.hidden();
    assertTrue(tree.visible(Set.of(edit)).isEmpty());
  }

  @Test public void externalLinksRejectInvalidDestinationsAndMissingPermission() {
    assertFalse(FrontendURI.create("/system/user").isExternalLink());
    assertTrue(FrontendURI.create("HTTPS://example.org").isExternalLink());
    for (String path : List.of("//example.org", "javascript:alert(1)", "https:foo", "https://a@b.org")) {
      assertFalse(FrontendURI.create(path).isExternalLink());
    }
    assertThrows(IllegalArgumentException.class, () -> FrontendResource.createExternalLink(
        ResourceId.of(2), ResourceId.of(0), ResourceName.of("Docs"), FrontendURI.create("https://example.org"),
        null, 0, "link", "帮助", false, "", now));
  }

  @Test public void derivesOnlyGrantedMenusAndAllAncestors() {
    FrontendResource root = directory(1, 0);
    FrontendResource folder = directory(2, 1);
    FrontendResource page = FrontendResource.createMenu(ResourceId.of(3), folder.getId(), ResourceName.of("Users"),
        FrontendURI.create("/users"), "system/user/index", 2, "", "用户", true, false, false, false, "", "", now);
    BackendResource api = BackendResource.create(ResourceId.of(4), page.getId(),
        BackendURI.of("/api/users/{id}", "get"), read, "", "详情", now);
    api.identify(ResourceName.of("Detail"), 0);
    var tree = new ResourceTree(List.of(root, folder, page, api, directory(5, 0)));
    tree.validate(api);
    tree.validate(page);
    assertEquals(List.of(root, folder, page), tree.visible(Set.of(read)));
    assertTrue(tree.visible(Set.of(edit)).isEmpty());
    assertThrows(IllegalArgumentException.class, () -> tree.requireRemovable(page));
    api.changeParentId(root.getId());
    assertThrows(IllegalArgumentException.class, () -> tree.validate(api));
    root.changeParentId(folder.getId());
    assertThrows(IllegalArgumentException.class, () -> tree.validate(root));
  }
}
