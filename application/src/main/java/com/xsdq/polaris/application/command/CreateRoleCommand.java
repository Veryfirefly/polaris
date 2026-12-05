package com.xsdq.polaris.application.command;

import java.util.Set;

/**
 * 新建角色命令.
 *
 * @param name 角色名称
 * @param entity 角色标识
 * @param description 角色描述(可空)
 * @param permissionIds 权限id集合
 * @author XiaoYu
 * @since 2026/12/5 22:19
 */
public record CreateRoleCommand(
		String name,
		String entity,
		String description,
		Set<Long> permissionIds) {
}
