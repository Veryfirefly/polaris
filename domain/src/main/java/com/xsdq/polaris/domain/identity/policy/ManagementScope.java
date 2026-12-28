package com.xsdq.polaris.domain.identity.policy;

import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.role.Role;
import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.domain.identity.model.user.UserId;

import java.util.*;

/** 修改范围与可分配范围分开判断。角色成员变更不能借助禁用角色预埋高权限。 */
public record ManagementScope(UserId operator, boolean admin, Set<PermissionId> permissions) {
  public ManagementScope {
    permissions = Set.copyOf(permissions);
  }

  public void requireAdmin() {
    require(admin, "仅系统管理员可执行该操作");
  }

  public void checkLinkPermission(PermissionId permission) {
    require(admin || permission != null && permissions.contains(permission), "外链权限超出管理范围");
  }

  public boolean manages(Role role) {
    return admin || !role.isSystemAdmin() && permissions.containsAll(role.getPermissionIds());
  }

  public boolean assigns(Role role) {
    return (admin || !role.isSystemAdmin()) && permissions.containsAll(role.getPermissionIds());
  }

  public void checkGrants(Role role, Set<PermissionId> target) {
    if (role.isSystemAdmin()) requireAdmin();
    Set<PermissionId> changed = new HashSet<>(role.getPermissionIds());
    for (PermissionId id : target) {
      if (!changed.remove(id)) changed.add(id);
    }
    require(permissions.containsAll(changed), "不能变更自身权限范围外的授权");
  }

  public void checkRoles(UserId target, Set<RoleId> before, Set<RoleId> after, Collection<Role> roles) {
    if (!admin && operator.equals(target)) require(before.equals(after), "不能修改自己的角色");
    Set<RoleId> unknown = new HashSet<>(after);
    for (Role role : roles) {
      RoleId id = role.getRoleId();
      unknown.remove(id);
      if (before.contains(id) != after.contains(id)) {
        require(assigns(role), "角色超出可分配范围: " + role.getName());
      }
    }
    require(unknown.isEmpty(), "角色不存在或已删除");
  }

  public static void require(boolean allowed, String message) {
    if (!allowed) throw new BizException(BizCode.ACCESS_DENIED, message);
  }
}
