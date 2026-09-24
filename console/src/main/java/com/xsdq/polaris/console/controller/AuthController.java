package com.xsdq.polaris.console.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 *
 * @author XiaoYu
 * @since 2026/9/18 11:16
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

	@PostMapping("/login")
	public void login() {

	}
}
