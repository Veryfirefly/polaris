package com.xsdq.polaris.console.controller;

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

	@GetMapping
	public void me() {
		// todo 返回当前用户的信息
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
