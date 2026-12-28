package com.xsdq.polaris.application.identity.dto.permission;

import java.time.LocalDateTime;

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
							LocalDateTime updateTime) {}
