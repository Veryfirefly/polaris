package com.xsdq.polaris.application.identity.service;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.identity.assembler.UserAssembler;
import com.xsdq.polaris.application.identity.dto.role.RoleDTO;
import com.xsdq.polaris.application.identity.dto.user.UserDTO;
import com.xsdq.polaris.application.identity.policy.LoginRestriction;
import com.xsdq.polaris.application.transaction.ReadTransaction;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.domain.identity.model.user.Account;
import com.xsdq.polaris.domain.identity.model.user.User;
import com.xsdq.polaris.domain.identity.repository.UserRepository;

import java.util.Set;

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
	 * @throws BizException 账号格式错误或用户不存在.
	 */
	@ReadTransaction
	public UserDTO loadUserForAuth(String account) {
		Account login;
		try {
			login = Account.of(account);
		} catch (IllegalArgumentException invalidAccount) {
			AuditFacts.failure("INVALID_REQUEST");
			throw new BizException(BizCode.BAD_CREDENTIALS, "用户名或密码错误");
		}
		User user = userRepository.findByAccount(login)
				.orElseThrow(() -> new BizException(BizCode.USER_NOT_FOUND, "用户名或密码错误"));

		AuditFacts.identify(user.getUserId().value());
		// 保留密码校验所需的信息，冻结账号无需加载权限。
		Set<RoleDTO> roles = user.isNormal()
				? permissionAppService.retrieveEffectiveRoles(user.getRoleIds()) : Set.of();
		return UserAssembler.toAuthDTO(user, roles, LoginRestriction.evaluate(user, roles));
	}

}
