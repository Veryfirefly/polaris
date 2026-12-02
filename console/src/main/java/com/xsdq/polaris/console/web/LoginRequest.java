package com.xsdq.polaris.console.web;

/**
 * 登录请求体.
 *
 * @author XiaoYu
 * @since 2026/12/2 23:00
 */
public record LoginRequest(String account, String password) {

	public LoginRequest {
		if (account == null || account.isBlank()) {
			throw new IllegalArgumentException("账号不能为空");
		}
		if (password == null || password.isBlank()) {
			throw new IllegalArgumentException("密码不能为空");
		}
	}
}
