package com.xsdq.polaris.domain.identity.model.role;


import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import com.xsdq.polaris.common.utils.Util;
import com.xsdq.polaris.domain.identity.model.BaseEntity;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.resource.ResourceId;

/**
 * @author XiaoYu
 * @since 2026/8/11 15:47
 */
public class Role extends BaseEntity {

  private final RoleId roleId;
  private boolean systemAdmin;
  private String name;
  private final RoleEntity entity;
  private String description;
  private RoleStatus status;
  private final Set<PermissionId> permissionIds;
  private final Set<ResourceId> resourceIds;

  Role(
      RoleId roleId,
      String name,
      RoleEntity entity,
      String description,
      RoleStatus status,
      Set<PermissionId> permissionIds,
      Set<ResourceId> resourceIds,
      LocalDateTime createTime,
      LocalDateTime updateTime) {
    super(createTime, updateTime);
    this.roleId = roleId;
    this.name = name;
    this.entity = entity;
    this.description = description;
    this.status = status;
    this.permissionIds = Util.copyHashSetIfPresent(permissionIds);
    this.resourceIds = (resourceIds == null) ? new HashSet<>() : new HashSet<>(resourceIds);
  }

  public boolean hasPermission(PermissionId permissionId) {
    return permissionIds.contains(permissionId);
  }

  public void grantPermission(PermissionId permissionId) {
    if (!permissionIds.add(permissionId))
      throw new IllegalStateException("角色已拥有该权限");

    markUpdated();
  }

  public void revokePermission(PermissionId permissionId) {
    if (!permissionIds.remove(permissionId))
      throw new IllegalStateException("角色未拥有该权限");

    markUpdated();
  }

  public boolean hasMenu(ResourceId resourceId) {
    return resourceIds.contains(resourceId);
  }

  public void assignMenu(ResourceId resourceId) {
    if (!resourceIds.add(resourceId))
      throw new IllegalStateException("已为当前角色分配该菜单");

    markUpdated();
  }

  public void removeMenu(ResourceId resourceId) {
    if (!resourceIds.remove(resourceId))
      throw new IllegalStateException("已为当前角色移除该菜单");

    markUpdated();
  }

  public boolean isSystemAdmin() {
    return systemAdmin;
  }

  public void requireRemovable() {
    if (systemAdmin) throw new IllegalArgumentException("系统管理员角色不能删除或禁用");
  }

  public void disable() {
    requireRemovable();
    if (this.status == RoleStatus.DISABLED)
      throw new IllegalStateException("角色已禁止使用");

    this.status = RoleStatus.DISABLED;
    markUpdated();
  }

  public void enable() {
    if (this.status == RoleStatus.ENABLED)
      throw new IllegalStateException("角色已启用");

    this.status = RoleStatus.ENABLED;
    markUpdated();
  }

  public void changeName(String newName) {
    if (newName == null || newName.isBlank())
      throw new IllegalArgumentException("角色名不能为空");

    this.name = newName;
    markUpdated();
  }

  public void changeDescription(String newDescription) {
    // 修改角色描述时，传入的字符串可以为空
    this.description = newDescription;
    markUpdated();
  }

  public boolean isEnable() {
    return status == RoleStatus.ENABLED;
  }

  public RoleId getRoleId() {
    return roleId;
  }

  public String getName() {
    return name;
  }

  public RoleEntity getEntity() {
    return entity;
  }

  public String getDescription() {
    return description;
  }

  public RoleStatus getStatus() {
    return status;
  }

  public Set<PermissionId> getPermissionIds() {
    return Collections.unmodifiableSet(permissionIds);
  }

  public Set<ResourceId> getMenuIds() {
    return Collections.unmodifiableSet(resourceIds);
  }

  public static Role create(
      RoleId roleId,
      String name,
      RoleEntity entity,
      String description,
      Set<PermissionId> permissionIds,
      Set<ResourceId> resourceIds,
      LocalDateTime createTime) {
    if (name == null || name.isBlank()) throw new IllegalArgumentException("角色名不能为空");
    return new Role(
        roleId,
        name,
        entity,
        description,
        RoleStatus.ENABLED,
        permissionIds,
            resourceIds,
        createTime,
        createTime);
  }

  public static Role reconstitute(
      RoleId id, String name, RoleEntity entity, String description, RoleStatus status,
      Set<PermissionId> permissions, Set<ResourceId> menus, LocalDateTime created,
      LocalDateTime updated, boolean systemAdmin) {
    Role role = reconstitute(id, name, entity, description, status, permissions, menus, created, updated);
    role.systemAdmin = systemAdmin;
    return role;
  }

  public static Role reconstitute(
      RoleId roleId,
      String name,
      RoleEntity entity,
      String description,
      RoleStatus status,
      Set<PermissionId> permissionIds,
      Set<ResourceId> resourceIds,
      LocalDateTime createTime,
      LocalDateTime updateTime) {
    return new Role(
        roleId, name, entity, description, status, permissionIds, resourceIds, createTime, updateTime);
  }
}
