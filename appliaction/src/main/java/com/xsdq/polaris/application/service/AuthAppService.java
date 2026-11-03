package com.xsdq.polaris.application.service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.application.dto.PermissionDTO;
import com.xsdq.polaris.application.dto.RoleDTO;
import com.xsdq.polaris.application.dto.UserDTO;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.domain.model.role.Permission;
import com.xsdq.polaris.domain.model.role.Role;
import com.xsdq.polaris.domain.model.user.Account;
import com.xsdq.polaris.domain.model.user.User;
import com.xsdq.polaris.domain.repository.UserRepository;
import com.xsdq.polaris.domain.service.RolePermissionDomainService;

import org.springframework.transaction.annotation.Transactional;

/**
 *
 * @author XiaoYu
 * @since 2026/9/14 16:24
 */
public class AuthAppService {

	private final UserRepository userRepository;
	private final RolePermissionDomainService rolePermissionDomainService;

	public AuthAppService(UserRepository userRepository,
						  RolePermissionDomainService rolePermissionDomainService) {
		this.userRepository = userRepository;
		this.rolePermissionDomainService = rolePermissionDomainService;
	}

	@Transactional(readOnly = true)
	public UserDTO loadUserForAuth(String account) {
		User user = userRepository.findByAccount(Account.of(account))
				.orElseThrow(() -> new BizException(BizCode.USER_NOT_FOUND, "用户名或密码错误"));

		if (!user.isNormal()) {
			throw new BizException(BizCode.FORBIDDEN, "用户已被禁止访问");
		}

		// 通过查询出来的角色ID集合去拿到已启用的角色ID, 用户身上的角色ID可能存在未启用的, 拿到启用的角色ID并且覆写未启用的。
		Map<Role, List<Permission>> effectivePermissions = rolePermissionDomainService.listEffectivePermissionsByRoleIds(user.getRoleIds());
		Set<RoleDTO> roles = new HashSet<>();
		// todo 业务逻辑复用, PermissionAppService -> 拿到permissionDTOs.
		for (Map.Entry<Role, List<Permission>> entry : effectivePermissions.entrySet()) {
			Role role = entry.getKey();
			Set<PermissionDTO> permissions = entry.getValue()
							.stream()
							.map(PermissionDTO::from)
							.collect(Collectors.toSet());

			roles.add(RoleDTO.from(role, permissions));
		}
		return UserDTO.from(user, roles);
	}

}
