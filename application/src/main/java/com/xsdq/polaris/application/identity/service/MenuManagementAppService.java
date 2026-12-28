package com.xsdq.polaris.application.identity.service;

import static com.xsdq.polaris.application.identity.service.AuditFields.snapshot;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.identity.assembler.MenuAssembler;
import com.xsdq.polaris.application.identity.command.menu.SaveMenuCommand;
import com.xsdq.polaris.application.identity.dto.menu.MenuRecordDTO;
import com.xsdq.polaris.application.identity.port.ApiPatternPolicy;
import com.xsdq.polaris.application.transaction.ReadTransaction;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.domain.identity.model.permission.Permission;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.resource.*;
import com.xsdq.polaris.domain.identity.policy.ManagementScope;
import com.xsdq.polaris.domain.identity.policy.ResourceTree;
import com.xsdq.polaris.domain.identity.repository.PermissionRepository;
import com.xsdq.polaris.domain.identity.repository.ResourceRepository;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public class MenuManagementAppService {
  private final ResourceRepository resources;
  private final PermissionRepository permissions;
  private final ManagementAccess access;
  private final ApiPatternPolicy patterns;

  public MenuManagementAppService(ResourceRepository resources, PermissionRepository permissions,
                               ManagementAccess access, ApiPatternPolicy patterns) {
    this.resources = resources;
    this.permissions = permissions;
    this.access = access;
    this.patterns = patterns;
  }

  @ReadTransaction
  public List<MenuRecordDTO> list() {
    var codes = permissions.findAll().stream()
        .collect(Collectors.toMap(Permission::getId, p -> p.getEntity().entity()));
    return resources.findAll().stream().sorted(Comparator.comparingInt(Resource::getSort)
        .thenComparingLong(r -> r.getId().value()))
        .map(r -> MenuAssembler.toRecordDTO(r, codes.get(r.getPermissionId())))
        .toList();
  }

  @WriteTransaction(replayable = true)
  public void save(Long id, SaveMenuCommand input) {
    var scope = access.write(id == null ? "system:menu:create" : "system:menu:update");
    if (input.type() < 0 || input.type() > 2 || input.sort() < 0 || input.title() == null
        || input.title().isBlank() || input.title().length() > 64)
      throw new IllegalArgumentException("请检查类型、排序和名称");
    ResourceType type = ResourceType.of(input.type());
    Resource existing = id == null ? null : find(id);
    if (existing != null && type != existing.getType()) throw new IllegalArgumentException("不能更改节点类型");
    if (type == ResourceType.API) scope.requireAdmin();
    List<Resource> nodes = resources.findAll();
    var before = snapshot(existing);
    Resource node = type == ResourceType.API
        ? api(input, (BackendResource) existing, nodes)
        : page(input, (FrontendResource) existing, type, scope);
    node.changeTitle(input.title().trim());
    node.changeParentId(ResourceId.of(input.parentId()));
    node.changeRemark(input.remark());
    new ResourceTree(nodes).validate(node);
    ResourceId saved = resources.save(node);
    AuditFacts.change(saved.value(), before, snapshot(node));
  }

  private PermissionId enabledPermission(Long id) {
    if (id == null) throw new IllegalArgumentException("请选择关联权限");
    PermissionId permission = PermissionId.of(id);
    permissions.findById(permission).filter(Permission::isEnabled)
        .orElseThrow(() -> new IllegalArgumentException("关联权限不存在或已禁用"));
    return permission;
  }

  private BackendResource api(SaveMenuCommand input, BackendResource api, List<Resource> nodes) {
    PermissionId permission = enabledPermission(input.permissionId());
    BackendURI uri = BackendURI.of(input.url(), input.method());
    ResourceId id = api == null ? ResourceId.of(0) : api.getId();
    patterns.validate(uri, nodes.stream().filter(BackendResource.class::isInstance)
        .map(BackendResource.class::cast).filter(node -> !node.getId().equals(id))
        .map(BackendResource::getBackendUri).toList());
    if (api == null) {
      api = BackendResource.create(id, ResourceId.of(input.parentId()), uri, permission,
          input.remark(), input.title(), LocalDateTime.now());
    } else {
      if (api.isBuiltin() && (!api.getBackendUri().equals(uri) || !api.getPermissionId().equals(permission)
          || api.getParentId().value() != input.parentId()))
        throw new IllegalArgumentException("不能更改核心接口的鉴权规则和归属");
      api.changeBackendUri(uri);
      api.changePermissionId(permission);
    }
    api.identify(ResourceName.of(input.name()), input.sort());
    return api;
  }

  private FrontendResource page(SaveMenuCommand input, FrontendResource page, ResourceType type,
                                 ManagementScope scope) {
    ResourceName name = ResourceName.of(input.name());
    if (List.of("index", "login", "404", "403", "500").contains(input.name()))
      throw new IllegalArgumentException("该路由标识由系统保留");
    if (input.path() == null || input.path().length() > 128)
      throw new IllegalArgumentException("请输入不超过 128 个字符的路径或地址");
    FrontendURI path = FrontendURI.create(input.path());
    if (page != null && page.isExternalLink() != path.isExternalLink())
      throw new IllegalArgumentException("不能切换已有菜单的跳转方式");
    if (path.isExternalLink()) {
      if (type != ResourceType.MENU) throw new IllegalArgumentException("外链只能配置为菜单");
      if (page != null) scope.checkLinkPermission(page.getPermissionId());
      PermissionId permission = enabledPermission(input.permissionId());
      scope.checkLinkPermission(permission);
      if (page == null) {
        page = FrontendResource.createExternalLink(ResourceId.of(0), ResourceId.of(input.parentId()), name,
            path, permission, input.sort(), input.icon(), input.title(), input.hidden(), input.remark(), LocalDateTime.now());
      } else {
        page.changeExternalLink(path, permission);
      }
    } else {
      page = internalPage(input, page, type, name, path);
    }
    page.changeMenuName(name);
    page.changeIcon(input.icon());
    page.changeSort(input.sort());
    if (input.hidden()) page.hidden(); else page.visible();
    return page;
  }

  private FrontendResource internalPage(SaveMenuCommand input, FrontendResource page, ResourceType type,
                                         ResourceName name, FrontendURI path) {
    if (input.permissionId() != null) throw new IllegalArgumentException("站内菜单通过下级接口推导权限");
    if (!input.path().matches("/[a-zA-Z0-9_/-]+") || input.path().contains("//"))
      throw new IllegalArgumentException("请输入有效的站内路由路径");
    if (type == ResourceType.MENU && (input.component() == null || input.component().length() > 128 || !input.component().matches("[a-zA-Z0-9_/-]+")))
      throw new IllegalArgumentException("请输入有效的组件路径");
    if (type == ResourceType.DIRECTORY && input.redirect() != null && !input.redirect().isBlank()
        && (input.redirect().length() > 128 || !input.redirect().matches("/[a-zA-Z0-9_/-]+") || input.redirect().contains("//")
            || input.redirect().equals(input.path())))
      throw new IllegalArgumentException("请检查重定向路径");
    if (page == null) {
      var now = LocalDateTime.now();
      page = type == ResourceType.DIRECTORY
          ? FrontendResource.createDirectory(ResourceId.of(0), name, path, input.redirect(),
              input.sort(), input.icon(), input.title(), input.hidden(), input.remark(), now)
          : FrontendResource.createMenu(ResourceId.of(0), ResourceId.of(input.parentId()), name,
              path, input.component(), input.sort(), input.icon(), input.title(), input.cacheable(),
              input.hidden(), input.hiddenHeader(), false, null, input.remark(), now);
    }
    if (page.isBuiltin() && (!page.getName().equals(name) || !page.getFrontendUri().equals(path)
        || !Objects.equals(page.getComponent(), input.component()) || input.hidden()
        || page.getParentId().value() != input.parentId() || input.hiddenChildrenInMenu()))
      throw new IllegalArgumentException("不能更改核心菜单的路由或隐藏核心菜单");
    page.changeFrontendUri(path);
    if (type == ResourceType.MENU) page.changeComponent(input.component());
    else page.changeRedirect(input.redirect());
    if (input.cacheable()) page.cacheable(); else page.uncacheable();
    if (input.hiddenHeader()) page.hiddenPageHeader(); else page.visiblePageHeader();
    if (input.hiddenChildrenInMenu()) page.hiddenChildrenInMenu(); else page.visibleChildrenInMenu();
    return page;
  }

  @WriteTransaction(replayable = true)
  public void remove(long id) {
    var scope = access.write("system:menu:delete");
    Resource node = find(id);
    if (node.isBackendMenu()) scope.requireAdmin();
    if (node instanceof FrontendResource link && link.isExternalLink()) scope.checkLinkPermission(link.getPermissionId());
    new ResourceTree(resources.findAll()).requireRemovable(node);
    resources.remove(node);
    AuditFacts.change(id, snapshot(node), java.util.Map.of());
  }

  private Resource find(long id) {
    return resources.findById(ResourceId.of(id)).orElseThrow(() -> new IllegalArgumentException("节点不存在"));
  }
}
