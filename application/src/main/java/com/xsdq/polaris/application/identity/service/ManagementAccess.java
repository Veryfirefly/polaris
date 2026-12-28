package com.xsdq.polaris.application.identity.service;

import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.domain.identity.model.permission.Permission;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.role.Role;
import com.xsdq.polaris.domain.identity.model.user.User;
import com.xsdq.polaris.domain.identity.policy.ManagementScope;
import com.xsdq.polaris.domain.identity.repository.*;

import java.util.Set;
import java.util.stream.Collectors;

public class ManagementAccess {
  private final OperatorContext operator;
  private final UserRepository users;
  private final RoleRepository roles;
  private final PermissionRepository permissions;

  public ManagementAccess(OperatorContext operator, UserRepository users, RoleRepository roles,
                          PermissionRepository permissions) {
    this.operator = operator;
    this.users = users;
    this.roles = roles;
    this.permissions = permissions;
  }

  public ManagementScope write(String code) {
    operator.lockAdministration();
    return scope(code);
  }

  public ManagementScope current() {
    return scope(null);
  }

  private ManagementScope scope(String code) {
    User user = users.findById(operator.currentId()).filter(User::isNormal)
        .orElseThrow(() -> new BizException(BizCode.UNAUTHORIZED, "用户不存在或已冻结"));
    var active = roles.findByIds(user.getRoleIds()).stream().filter(Role::isEnable).toList();
    Set<PermissionId> granted = active.stream().flatMap(role -> role.getPermissionIds().stream())
        .collect(Collectors.toSet());
    var enabled = permissions.findByIds(granted).stream().filter(Permission::isEnabled).toList();
    ManagementScope.require(code == null || enabled.stream().anyMatch(p -> p.getEntity().entity().equals(code)),
        "没有该操作权限");
    return new ManagementScope(user.getUserId(), active.stream().anyMatch(Role::isSystemAdmin),
        enabled.stream().map(Permission::getId).collect(Collectors.toSet()));
  }
}
