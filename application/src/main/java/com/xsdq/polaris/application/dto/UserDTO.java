package com.xsdq.polaris.application.dto;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.application.security.LoginRestriction;
import com.xsdq.polaris.domain.model.user.User;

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

	public static UserDTO from(User user, Set<RoleDTO> roles) {
		return new UserDTO(
				user.getUserId().value(),
				user.getSessionVersion(),
				user.getAccount().value(),
				user.getPassword().encodedValue(),
				user.getNickname(),
				// 邮箱允许为空(管理端创建用户时可不填), 认证流程不能因此失败.
				user.getEmail() == null ? null : user.getEmail().address(),
				user.getContact(),
				user.getAddress(),
				user.getAvatar(),
				user.getStatus().getStatus(),
				roles,
				LoginRestriction.evaluate(user, roles),
				user.getCreateTime(),
				user.getUpdateTime()
		);
	}
}
