package com.xsdq.polaris.domain.model.role;


import com.xsdq.polaris.domain.BaseEntity;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * @author XiaoYu
 * @since 2026/8/11 15:47
 */
public class Permission extends BaseEntity {

  private final PermissionId id;
  private String name;
  private final PermissionEntity entity;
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

  /**
   * 租户若修改了权限名称, 会影响到所有租户的显示, 租户不可修改,
   * 但确实会存在修改权限名称的情况.
   * <ul>
   *     <li>第一种方式: 删除权限, 重新创建新名称权限, 并为各租户关联, 代价较高</li>
   *     <li>第二种方式: 直接修改权限名称, 但需要设计一个PermissionModifyRightsChecker用于判断当前用户是否有能力修改, 不用重新关联, 代价较小</li>
   * </ul>
   */
  public void changeName(String newName) {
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
