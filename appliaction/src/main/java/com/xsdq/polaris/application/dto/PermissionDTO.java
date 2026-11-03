package com.xsdq.polaris.application.dto;

import java.time.LocalDateTime;

import com.xsdq.polaris.domain.model.role.Permission;

/**
 *
 * @author XiaoYu
 * @since 2026/9/18 15:57
 */
public record PermissionDTO(long id,
							String name,
							String entity,
							String description,
							LocalDateTime createTime,
							LocalDateTime updateTime) {

	public static PermissionDTO from(Permission permission) {
		return new PermissionDTO(
				permission.getId().value(),
				permission.getName(),
				permission.getEntity().entity(),
				permission.getDescription(),
				permission.getCreateTime(),
				permission.getUpdateTime()
		);
	}
}
