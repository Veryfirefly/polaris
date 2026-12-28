package com.xsdq.polaris.domain.identity.model.permission;

import java.util.Objects;

/**
 * @author XiaoYu
 * @since 2026/8/17 17:06
 */
public record PermissionEntity(String entity) {

  public PermissionEntity {
    if (entity == null || entity.isBlank())
      throw new IllegalArgumentException("权限实体不能为空");
  }

  @Override
  public boolean equals(Object o) {
    if (o == null || getClass() != o.getClass()) return false;
    PermissionEntity that = (PermissionEntity) o;
    return Objects.equals(entity, that.entity);
  }

  @Override
  public int hashCode() {
    return Objects.hashCode(entity);
  }

  public static PermissionEntity of(String entity) {
    return new PermissionEntity(entity);
  }
}
