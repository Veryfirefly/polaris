package com.xsdq.polaris.domain.identity.model.permission;


import com.xsdq.polaris.domain.identity.model.BaseEntity;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;

/**
 * @author XiaoYu
 * @since 2026/8/11 15:47
 */
public class Permission extends BaseEntity {

  private final PermissionId id;
  private String name;
  private PermissionEntity entity;
  private Set<PermissionId> dependencies = Set.of();
  private boolean builtin;
  private String description;
  private PermissionStatus status;

  Permission(
      PermissionId id,
      String name,
      PermissionEntity entity,
      String description,
      PermissionStatus status,
      LocalDateTime createTime,
      LocalDateTime updateTime) {
    super(createTime, updateTime);
    this.id = id;
    this.name = name;
    this.entity = entity;
    this.description = description;
    this.status = status;
  }

  public boolean isBuiltin() { return builtin; }

  public Set<PermissionId> dependencies() { return dependencies; }

  public void define(String name, PermissionEntity code, String description, Set<PermissionId> required) {
    if (!code.entity().matches("[a-zA-Z][a-zA-Z0-9:_-]{0,31}"))
      throw new IllegalArgumentException("权限码格式不正确，最多 32 个字符");
    if (builtin && !entity.equals(code)) throw new IllegalArgumentException("内置权限码不可更改");
    if (description != null && description.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 128)
      throw new IllegalArgumentException("描述最多 128 字节");
    if (name != null && name.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 64)
      throw new IllegalArgumentException("权限名称最多 64 字节");
    if (required.contains(id)) throw new IllegalArgumentException("权限不能依赖自身");
    changeName(name);
    changeDescription(description);
    entity = code;
    dependencies = Set.copyOf(required);
  }

  public void changeName(String newName) {
    if (newName == null || newName.isBlank() || newName.length() > 64)
      throw new IllegalArgumentException("请输入有效权限名称");
    this.name = newName;
    markUpdated();
  }

  /**
   * 权限描述同上, {@link Permission#changeName(String)}
   */
  public void changeDescription(String newDescription) {
    this.description = newDescription;
    markUpdated();
  }

  public void disable() {
    if (this.status == PermissionStatus.DISABLED)
      throw new IllegalStateException("修改失败, 该权限已为禁用状态");
    this.status = PermissionStatus.DISABLED;
    markUpdated();
  }

  public void enable() {
    if (this.status == PermissionStatus.ENABLED)
      throw new IllegalStateException("修改失败, 该权限已为启用状态");
    this.status = PermissionStatus.ENABLED;
    markUpdated();
  }

  public boolean isEnabled() {
    return this.status == PermissionStatus.ENABLED;
  }

  public PermissionId getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public PermissionEntity getEntity() {
    return entity;
  }

  public String getDescription() {
    return description;
  }

  public PermissionStatus getStatus() {
    return status;
  }

  @Override
  public boolean equals(Object o) {
    if (o == null || getClass() != o.getClass()) return false;
    Permission that = (Permission) o;
    return Objects.equals(id, that.id);
  }

  @Override
  public int hashCode() {
    return Objects.hashCode(id);
  }

  public static Permission create(
      PermissionId id,
      String name,
      PermissionEntity entity,
      String description,
      LocalDateTime createTime) {
    return new Permission(
        id, name, entity, description, PermissionStatus.ENABLED, createTime, createTime);
  }

  public static Permission reconstitute(
      PermissionId id, String name, PermissionEntity code, String description,
      PermissionStatus status, LocalDateTime created, LocalDateTime updated,
      Set<PermissionId> dependencies, boolean builtin) {
    Permission permission = reconstitute(id, name, code, description, status, created, updated);
    permission.dependencies = Set.copyOf(dependencies);
    permission.builtin = builtin;
    return permission;
  }

  public static Permission reconstitute(
      PermissionId id,
      String name,
      PermissionEntity entity,
      String description,
      PermissionStatus status,
      LocalDateTime createTime,
      LocalDateTime updateTime) {
	  return new Permission(id, name, entity, description, status, createTime, updateTime);
  }
}
