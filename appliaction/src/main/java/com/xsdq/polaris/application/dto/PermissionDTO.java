package com.xsdq.polaris.application.dto;

import java.time.LocalDateTime;

/**
 *
 * @author XiaoYu
 * @since 2026/9/18 15:57
 */
public record PermissionDTO(Long id,
							String name,
							String code,
							String description,
							LocalDateTime createTime,
							LocalDateTime updateTime) {
}
