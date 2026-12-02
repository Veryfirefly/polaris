package com.xsdq.polaris.console.controller;

import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.web.CurrentUserResponse;
import com.xsdq.polaris.infrastructure.security.PolarisUserDetails;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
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

	@GetMapping("/{userId}")
	public void userInfo(@PathVariable Long userId) {
		// todo 指定查询某个用户信息
	}

	@PutMapping("/{userId}")
	public void updateUserInfo(@PathVariable Long userId) {
		// todo 指定修改某个用户信息
	}

	@GetMapping("/list")
	public void users() {
		// todo 获取用户列表
	}

	@PostMapping
	public void createUser() {

	}
}
