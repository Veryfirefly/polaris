package com.xsdq.polaris.application.identity.policy;

import com.xsdq.polaris.application.identity.dto.role.RoleDTO;
import com.xsdq.polaris.domain.identity.model.user.User;
import java.util.Set;

/** 登录限制与审计原因一一对应，只有密码验证通过后才能向调用方反馈。 */
public enum LoginRestriction {
  ACCOUNT_FROZEN("当前账号已被冻结"),
  NO_ROLE("当前账号未分配角色"),
  NO_ENABLED_ROLE("当前账号没有已启用的角色"),
  NO_PERMISSION("当前账号的角色没有有效权限");

  private final String message;

  LoginRestriction(String message) {
    this.message = message;
  }

  public String message() {
    return message + "，请联系管理员";
  }

  public static LoginRestriction evaluate(User user, Set<RoleDTO> enabledRoles) {
    if (!user.isNormal()) return ACCOUNT_FROZEN;
    if (user.getRoleIds().isEmpty()) return NO_ROLE;
    if (enabledRoles.isEmpty()) return NO_ENABLED_ROLE;
    if (enabledRoles.stream().allMatch(role -> role.permissions().isEmpty())) return NO_PERMISSION;
    return null;
  }
}
