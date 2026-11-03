package com.xsdq.polaris.infrastructure.security;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

/**
 *
 * @author XiaoYu
 * @since 2026/9/17 18:09
 */
public class DefaultAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

	private TokenManager tokenManager;

	@Override
	public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
			Authentication authentication) throws IOException, ServletException {
		if (authentication.getPrincipal() != null
				&& authentication.getPrincipal() instanceof PolarisUserDetails pud) {

		}
	}
}
