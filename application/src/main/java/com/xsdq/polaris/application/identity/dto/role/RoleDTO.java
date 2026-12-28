package com.xsdq.polaris.application.identity.dto.role;

import com.xsdq.polaris.application.identity.dto.permission.PermissionDTO;

import java.time.LocalDateTime;
import java.util.Set;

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
					  LocalDateTime updateTime) {}
