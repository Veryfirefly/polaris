package com.xsdq.polaris.application.dto;

import java.time.LocalDateTime;
import java.util.Set;

import com.xsdq.polaris.domain.model.role.Role;

/**
 *
 * @author XiaoYu
 * @since 2026/9/16 15:33
 */
public record RoleDTO(long id,
					  String name,
					  String entity,
					  String description,
					  short status, boolean systemAdmin,
					  Set<PermissionDTO> permissions,
					  LocalDateTime createTime,
					  LocalDateTime updateTime) {

	public static RoleDTO from(Role role, Set<PermissionDTO> permissions) {
		return new RoleDTO(role.getRoleId().value(),
				role.getName(),
				role.getEntity().entity(),
				role.getDescription(),
				role.getStatus().getValue(), role.isSystemAdmin(),
				permissions,
				role.getCreateTime(),
				role.getUpdateTime()
		);
	}
}
