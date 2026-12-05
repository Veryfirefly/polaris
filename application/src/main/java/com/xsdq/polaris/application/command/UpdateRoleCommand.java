package com.xsdq.polaris.application.command;

import java.util.Set;

/**
 * 修改角色命令.
 *
 * @param name 角色名称
 * @param description 角色描述(可空)
 * @param permissionIds 权限id集合
 * @author XiaoYu
 * @since 2026/12/5 22:20
 */
public record UpdateRoleCommand(
		String name,
		String description,
		Set<Long> permissionIds) {
}
