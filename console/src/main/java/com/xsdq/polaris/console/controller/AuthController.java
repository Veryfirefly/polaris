package com.xsdq.polaris.console.controller;

import com.xsdq.polaris.console.audit.AuditIgnore;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.application.identity.dto.menu.MenuRouterDTO;
import com.xsdq.polaris.application.identity.service.MenuAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.web.LoginRequest;
import com.xsdq.polaris.console.web.LoginResponse;
import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.infrastructure.security.PolarisUserDetails;
import com.xsdq.polaris.infrastructure.security.TokenManager;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口: 登录与当前用户菜单.
 *
 * <p>登出请参考{@link com.xsdq.polaris.infrastructure.security.DefaultLogoutSuccessHandler}.
 *
 * @author XiaoYu
 * @since 2026/9/18 11:16
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthenticationManager authenticationManager;
	private final TokenManager tokenManager;
	private final MenuAppService menuAppService;

	public AuthController(AuthenticationManager authenticationManager,
						  TokenManager tokenManager,
						  MenuAppService menuAppService) {
		this.authenticationManager = authenticationManager;
		this.tokenManager = tokenManager;
		this.menuAppService = menuAppService;
	}

	/**
	 * 用户登录: 校验账号密码并签发访问令牌.
	 *
	 * @param request 登录请求体.
	 * @return access token及其有效期.
	 */
	@AuditIgnore("登录结果单独记录在登录历史中")
	@PostMapping("/login")
	public Response<LoginResponse> login(@RequestBody LoginRequest request) {
		Authentication authentication = authenticationManager.authenticate(
				new UsernamePasswordAuthenticationToken(request.account(), request.password()));

		PolarisUserDetails userDetails = (PolarisUserDetails) authentication.getPrincipal();
		return Response.ok(LoginResponse.of(tokenManager.createToken(userDetails)));
	}

	/**
	 * 当前用户可见的前端菜单.
	 *
	 * <p>前端在页面刷新/路由初始化时重新拉取, 以体现权限变更后的菜单变化.
	 *
	 * @param authentication 当前认证信息.
	 * @return 前端菜单集合(扁平结构).
	 */
	@GetMapping("/menus")
	public Response<List<MenuRouterDTO>> menus(Authentication authentication) {
		PolarisUserDetails userDetails = (PolarisUserDetails) authentication.getPrincipal();
		Set<RoleId> roleIds = userDetails.getRoleIds()
				.stream()
				.map(RoleId::of)
				.collect(Collectors.toSet());
		return Response.ok(menuAppService.listEffectiveFrontendMenus(roleIds));
	}
}
