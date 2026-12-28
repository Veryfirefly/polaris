package com.xsdq.polaris.domain.identity.service;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.xsdq.polaris.domain.identity.model.permission.Permission;
import com.xsdq.polaris.domain.identity.model.role.Role;
import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.domain.identity.repository.PermissionRepository;

/**
 *
 * @author XiaoYu
 * @since 2026/9/3 11:18
 */
public class RolePermissionDomainService {

	private final RoleDomainService roleDomainService;
	private final PermissionRepository permissionRepository;

	public RolePermissionDomainService(
			RoleDomainService roleDomainService,
			PermissionRepository permissionRepository
	) {
		this.roleDomainService = roleDomainService;
		this.permissionRepository = permissionRepository;
	}

	/**
	 * 获取给定角色ID下所有的已启用的角色权限.
	 *
	 * @param roleIds 角色ID集合.
	 * @return 已启用的角色下拥有的所有已启用的权限.
	 */
	public Map<Role, List<Permission>> listEffectivePermissionsByRoleIds(Set<RoleId> roleIds) {
		List<Role> effectiveRoles = roleDomainService.listEffectiveRoles(roleIds);
		if (effectiveRoles.isEmpty()) {
			return Collections.emptyMap();
		}

		Map<Role, List<Permission>> effectivePermissions = new HashMap<>();
		for (Role role : effectiveRoles) {
			List<Permission> enabledPermissions = permissionRepository.findByIds(role.getPermissionIds())
					.stream()
					.filter(Permission::isEnabled)
					.toList();

			effectivePermissions.put(role, enabledPermissions);
		}
		return effectivePermissions;
	}
}
