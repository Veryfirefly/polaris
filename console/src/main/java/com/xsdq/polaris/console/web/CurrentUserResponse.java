package com.xsdq.polaris.console.web;

import java.util.List;

import com.xsdq.polaris.infrastructure.security.PolarisUserDetails;

import org.springframework.security.core.GrantedAuthority;

/**
 * 当前登录用户的响应载荷: 基本资料 + 权限码集合(供前端控制菜单与按钮显隐).
 *
 * @author XiaoYu
 * @since 2026/12/2 23:02
 */
public record CurrentUserResponse(
		long userId,
		String account,
		String nickname,
		String avatar,
		boolean systemAdmin,
		List<String> permissions) {

	public static CurrentUserResponse of(PolarisUserDetails userDetails) {
		return new CurrentUserResponse(
				userDetails.getId(),
				userDetails.getAccount(),
				userDetails.getNickname(),
				userDetails.getAvatar(),
				userDetails.isSystemAdmin(),
				userDetails.getAuthorities().stream()
						.map(GrantedAuthority::getAuthority)
						.toList());
	}
}
