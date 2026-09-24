package com.xsdq.polaris.domain.service;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.domain.model.role.Permission;
import com.xsdq.polaris.domain.model.role.PermissionId;
import com.xsdq.polaris.domain.model.role.Role;
import com.xsdq.polaris.domain.model.role.RoleId;
import com.xsdq.polaris.domain.model.role.TenantPermission;
import com.xsdq.polaris.domain.model.tenant.TenantId;
import com.xsdq.polaris.domain.repository.PermissionRepository;
import com.xsdq.polaris.domain.repository.RoleRepository;
import com.xsdq.polaris.domain.repository.TenantPermissionRepository;

/**
 *
 * @author XiaoYu
 * @since 2026/9/3 11:18
 */
public class PermissionDomainService {

	private final PermissionRepository permissionRepository;
	private final TenantPermissionRepository tenantPermissionRepository;
	private final RoleRepository roleRepository;

	public PermissionDomainService(PermissionRepository permissionRepository,
								   TenantPermissionRepository tenantPermissionRepository,
								   RoleRepository roleRepository) {
		this.permissionRepository = permissionRepository;
		this.tenantPermissionRepository = tenantPermissionRepository;
		this.roleRepository = roleRepository;
	}

	/**
	 * 获取当前租户下已启用的角色权限.
	 *
	 * @param tenantId 租户ID.
	 * @param roleIds 角色ID集合.
	 * @return 角色拥有的且租户已启用的权限.
	 */
	public List<Permission> listEffectivePermissions(TenantId tenantId, Set<RoleId> roleIds) {
		Set<PermissionId> enabledPermissionIds = tenantPermissionRepository.findAllByTenantId(tenantId)
				.stream()
				.filter(TenantPermission::isEnabled)
				.map(TenantPermission::getPermissionId)
				.collect(Collectors.toSet());

		if (enabledPermissionIds.isEmpty())
			return Collections.emptyList();

		Set<PermissionId> effectiveIds = roleIds.stream()
				.map(roleRepository::findById)
				.filter(Optional::isPresent)
				.map(Optional::get)
				.flatMap(role -> role.getPermissionIds().stream())
				.filter(enabledPermissionIds::contains)
				.collect(Collectors.toSet());

		if (effectiveIds.isEmpty())
			return Collections.emptyList();

		return permissionRepository.findByIds(effectiveIds);
	}

	public boolean assignPermissionToRole(Role role, PermissionId permissionId) {
		Optional<TenantPermission> tenantPermission = tenantPermissionRepository.findById(role.getTenantId(), permissionId);

		if (tenantPermission.isEmpty())
			return false;

		role.grantPermission(permissionId);
		return true;
	}
}
