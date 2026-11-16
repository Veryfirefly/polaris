package com.xsdq.polaris.application.service;

import java.util.Set;

import com.xsdq.polaris.application.dto.RoleDTO;
import com.xsdq.polaris.application.dto.UserDTO;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.domain.model.user.Account;
import com.xsdq.polaris.domain.model.user.User;
import com.xsdq.polaris.domain.repository.UserRepository;

import org.springframework.transaction.annotation.Transactional;

/**
 * 认证应用服务: 加载登录所需的用户聚合信息(用户 + 角色 + 细粒度权限).
 *
 * @author XiaoYu
 * @since 2026/9/14 16:24
 */
public class AuthAppService {

	private final UserRepository userRepository;
	private final PermissionAppService permissionAppService;

	public AuthAppService(UserRepository userRepository,
						  PermissionAppService permissionAppService) {
		this.userRepository = userRepository;
		this.permissionAppService = permissionAppService;
	}

	/**
	 * 按账号加载认证所需的用户信息, 包含已启用角色及其已启用权限.
	 *
	 * @param account 用户账号.
	 * @return 用户DTO(含角色与权限).
	 * @throws BizException 用户不存在({@link BizCode#USER_NOT_FOUND})或已被禁用({@link BizCode#USER_FROZEN}).
	 */
	@Transactional(readOnly = true)
	public UserDTO loadUserForAuth(String account) {
		User user = userRepository.findByAccount(Account.of(account))
				.orElseThrow(() -> new BizException(BizCode.USER_NOT_FOUND, "用户名或密码错误"));

		if (!user.isNormal()) {
			throw new BizException(BizCode.USER_FROZEN, "用户已被禁止访问");
		}

		Set<RoleDTO> roles = permissionAppService.retrieveEffectiveRoles(user.getRoleIds());
		return UserDTO.from(user, roles);
	}

}
