package com.xsdq.polaris.console.controller;

import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.web.CurrentUserResponse;
import com.xsdq.polaris.infrastructure.security.PolarisUserDetails;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前登录用户接口.
 *
 * <p>系统管理(用户/角色/权限)接口见 {@code com.xsdq.polaris.console.controller.system}.
 *
 * @author XiaoYu
 * @since 2026/10/23 10:08
 */
@RestController
@RequestMapping("/api/user")
public class UserController {

	/**
	 * 当前登录用户信息(含权限码集合), 前端在页面加载时调用.
	 *
	 * @param authentication 当前认证信息.
	 * @return 当前用户信息.
	 */
	@GetMapping
	public Response<CurrentUserResponse> me(Authentication authentication) {
		PolarisUserDetails userDetails = (PolarisUserDetails) authentication.getPrincipal();
		return Response.ok(CurrentUserResponse.of(userDetails));
	}
}
