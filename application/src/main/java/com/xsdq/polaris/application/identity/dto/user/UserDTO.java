package com.xsdq.polaris.application.identity.dto.user;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.application.identity.dto.permission.PermissionDTO;
import com.xsdq.polaris.application.identity.dto.role.RoleDTO;
import com.xsdq.polaris.application.identity.policy.LoginRestriction;

/**
 *
 * @author XiaoYu
 * @since 2026/9/16 11:19
 */
public record UserDTO(long userId,
					  long sessionVersion,
					  String account,
					  String password,
					  String nickname,
					  String email,
					  String contact,
					  String address,
					  String avatar,
					  short status,
					  Set<RoleDTO> roles,
					  LoginRestriction loginRestriction,
					  LocalDateTime createTime,
					  LocalDateTime updateTime) {

	public Set<PermissionDTO> permissions() {
		return roles.stream()
				.flatMap(role -> role.permissions().stream())
				.collect(Collectors.toSet());
	}
}
