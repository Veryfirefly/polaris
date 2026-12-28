package com.xsdq.polaris.application.identity.service;

import static com.xsdq.polaris.application.identity.service.AuditFields.snapshot;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.identity.assembler.MenuAssembler;
import com.xsdq.polaris.application.identity.assembler.PermissionAssembler;
import com.xsdq.polaris.application.identity.command.permission.SavePermissionCommand;
import com.xsdq.polaris.application.identity.dto.permission.GrantImpactDTO;
import com.xsdq.polaris.application.identity.dto.permission.PermissionDefinitionDTO;
import com.xsdq.polaris.application.transaction.ReadTransaction;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.domain.identity.model.permission.Permission;
import com.xsdq.polaris.domain.identity.model.permission.PermissionEntity;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.resource.*;
import com.xsdq.polaris.domain.identity.model.role.Role;
import com.xsdq.polaris.domain.identity.policy.ManagementScope;
import com.xsdq.polaris.domain.identity.policy.PermissionGraph;
import com.xsdq.polaris.domain.identity.repository.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public class PermissionManagementAppService {
  private final PermissionRepository permissions;
  private final ResourceRepository resources;
  private final RoleRepository roles;
  private final ManagementAccess access;

  public PermissionManagementAppService(PermissionRepository permissions, ResourceRepository resources,
                                     RoleRepository roles, ManagementAccess access) {
    this.permissions = permissions;
    this.resources = resources;
    this.roles = roles;
    this.access = access;
  }

  @ReadTransaction
  public List<PermissionDefinitionDTO> list() {
    List<Resource> nodes = resources.findAll();
    var titles = nodes.stream().collect(Collectors.toMap(node -> node.getId().value(), Resource::getTitle));
    var links = nodes.stream().filter(Resource::isFrontendMenu).filter(node -> node.getPermissionId() != null)
        .collect(Collectors.groupingBy(Resource::getPermissionId, Collectors.mapping(Resource::getTitle, Collectors.toList())));
    var apis = nodes.stream().filter(BackendResource.class::isInstance).map(BackendResource.class::cast)
        .sorted(Comparator.comparingInt(Resource::getSort).thenComparingLong(r -> r.getId().value()))
        .collect(Collectors.groupingBy(BackendResource::getPermissionId));
    return permissions.findAll().stream().sorted(Comparator.comparingLong(p -> p.getId().value())).map(p -> {
      var endpoints = apis.getOrDefault(p.getId(), List.of()).stream()
          .map(api -> MenuAssembler.toRecordDTO(api, p.getEntity().entity())).toList();
      var externalLinks = links.getOrDefault(p.getId(), List.of());
      String module = externalLinks.isEmpty() ? "未关联接口" : "外链菜单";
      if (!endpoints.isEmpty()) module = titles.getOrDefault(endpoints.getFirst().parentId(), "其他");
      return PermissionAssembler.toDefinitionDTO(p, endpoints, externalLinks, module);
    }).toList();
  }

  @WriteTransaction(replayable = true)
  public long create(SavePermissionCommand input) {
    ManagementScope scope = access.write("system:permission:manage");
    scope.requireAdmin();
    Permission permission = Permission.create(PermissionId.of(0), input.name(),
        PermissionEntity.of(input.entity()), input.description(), LocalDateTime.now());
    var graph = prepare(permission, input);
    Role admin = roles.findAll().stream().filter(Role::isSystemAdmin).findFirst()
        .orElseThrow(() -> new IllegalArgumentException("未配置系统管理员角色"));
    // 首次授权仅豁免新建权限自身，既有依赖仍必须在操作者授权范围内。
    Set<PermissionId> required = graph.missing(Set.of(permission.getId()));
    ManagementScope.require(scope.permissions().containsAll(required), "不能补齐自身权限范围外的依赖");
    PermissionId id = permissions.save(permission);
    var adminBefore = snapshot(admin);
    admin.grantPermission(id);
    required.stream().filter(dep -> !admin.hasPermission(dep)).forEach(admin::grantPermission);
    roles.save(admin);
    recordGrants(id.value(), admin, adminBefore);
    AuditFacts.change(id.value(), Map.of(), snapshot(permission));
    return id.value();
  }

  @ReadTransaction
  public Set<GrantImpactDTO> preview(long id, SavePermissionCommand input) {
    var scope = access.current();
    scope.requireAdmin();
    Permission permission = find(id);
    return impacts(prepare(permission, input), permission, roles.findAll(), scope);
  }

  @WriteTransaction(replayable = true)
  public void update(long id, SavePermissionCommand input) {
    ManagementScope scope = access.write("system:permission:manage");
    scope.requireAdmin();
    Permission permission = find(id);
    var before = snapshot(permission);
    PermissionGraph graph = prepare(permission, input);
    var allRoles = roles.findAll();
    var changes = impacts(graph, permission, allRoles, scope);
    var confirmed = input.confirmedImpacts() == null ? Set.of() : input.confirmedImpacts();
    if (!changes.equals(confirmed)) throw new IllegalArgumentException("授权影响已变化，请重新预览并确认");
    permissions.save(permission);
    AuditFacts.change(id, before, snapshot(permission));
    var byId = allRoles.stream().collect(Collectors.toMap(role -> role.getRoleId().value(), role -> role));
    for (GrantImpactDTO change : changes) {
      Role role = byId.get(change.roleId());
      var roleBefore = snapshot(role);
      change.permissionIds().stream().map(PermissionId::of).forEach(role::grantPermission);
      roles.save(role);
      recordGrants(id, role, roleBefore);
    }
  }

  private void recordGrants(long target, Role role, Map<String, Object> before) {
    String field = "角色 " + role.getRoleId().value() + " 的权限 ID";
    AuditFacts.change(target, Map.of(field, before.get("permissionIds")),
        Map.of(field, snapshot(role).get("permissionIds")));
  }

  private PermissionGraph prepare(Permission permission, SavePermissionCommand input) {
    if (input.dependencyIds() == null) throw new IllegalArgumentException("请提供依赖权限集合");
    var ids = input.dependencyIds().stream().map(PermissionId::of).collect(Collectors.toSet());
    permission.define(input.name(), PermissionEntity.of(input.entity()), input.description(), ids);
    List<Permission> definitions = new ArrayList<>(permissions.findAll());
    definitions.remove(permission);
    if (definitions.stream().anyMatch(p -> p.getEntity().entity().equalsIgnoreCase(input.entity())))
      throw new IllegalArgumentException("权限码已存在");
    if (definitions.stream().anyMatch(p -> ids.contains(p.getId()) && !p.isEnabled()))
      throw new IllegalArgumentException("不能依赖禁用的权限");
    definitions.add(permission);
    return new PermissionGraph(definitions);
  }

  private Set<GrantImpactDTO> impacts(PermissionGraph graph, Permission permission,
                                       List<Role> allRoles, ManagementScope scope) {
    Set<GrantImpactDTO> changes = new LinkedHashSet<>();
    for (Role role : allRoles) {
      if (!role.hasPermission(permission.getId())) continue;
      var required = graph.missing(role.getPermissionIds());
      if (required.isEmpty()) continue;
      ManagementScope.require(scope.permissions().containsAll(required), "不能补齐自身权限范围外的依赖");
      changes.add(new GrantImpactDTO(role.getRoleId().value(), role.getName(),
          required.stream().map(PermissionId::value).collect(Collectors.toSet()), graph.names(required)));
    }
    return changes;
  }

  @WriteTransaction(replayable = true)
  public void remove(long id) {
    access.write("system:permission:manage").requireAdmin();
    Permission permission = find(id);
    if (permission.isBuiltin()) throw new IllegalArgumentException("核心权限不可删除");
    List<String> links = new ArrayList<>();
    for (Resource node : resources.findAll()) {
      if (permission.getId().equals(node.getPermissionId()))
        links.add((node.isBackendMenu() ? "接口 " : "外链菜单 ") + node.getTitle());
    }
    for (Role role : roles.findAll()) {
      if (role.hasPermission(permission.getId())) links.add("角色 " + role.getName());
    }
    for (Permission other : permissions.findAll()) {
      if (other.dependencies().contains(permission.getId())) links.add("被以下权限依赖 " + other.getName());
      if (permission.dependencies().contains(other.getId())) links.add("依赖 " + other.getName());
    }
    if (!links.isEmpty()) throw new IllegalArgumentException("请先解除关联: " + String.join("、", links));
    permissions.remove(permission);
    AuditFacts.change(id, snapshot(permission), Map.of());
  }

  private Permission find(long id) {
    return permissions.findById(PermissionId.of(id)).orElseThrow(() -> new IllegalArgumentException("权限不存在"));
  }
}
