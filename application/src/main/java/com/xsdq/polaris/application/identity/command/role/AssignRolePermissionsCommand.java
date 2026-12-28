package com.xsdq.polaris.application.identity.command.role;

import java.util.Set;

/**
 * 角色权限分配命令.
 *
 * @param permissionIds 目标权限id集合(全量覆盖)
 * @author XiaoYu
 * @since 2026/12/5 22:21
 */
public record AssignRolePermissionsCommand(Set<Long> permissionIds) {
}
