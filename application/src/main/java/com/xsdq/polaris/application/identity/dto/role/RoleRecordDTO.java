package com.xsdq.polaris.application.identity.dto.role;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * 角色管理读模型: 供角色列表、编辑与权限分配使用.
 *
 * @param roleId 角色id
 * @param name 角色名称
 * @param entity 角色标识
 * @param description 角色描述
 * @param status 状态(0:禁用 1:启用)
 * @param permissionIds 已分配的权限id集合
 * @param createTime 创建时间
 * @param updateTime 更新时间
 * @author XiaoYu
 * @since 2026/12/5 22:13
 */
public record RoleRecordDTO(
		long roleId,
		String name,
		String entity,
		String description,
		short status,
		Set<Long> permissionIds,
		boolean systemAdmin,
		boolean manageable,
		boolean assignable,
		LocalDateTime createTime,
		LocalDateTime updateTime) {
}
