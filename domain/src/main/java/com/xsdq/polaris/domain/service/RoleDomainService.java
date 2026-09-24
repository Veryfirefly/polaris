package com.xsdq.polaris.domain.service;

import java.util.List;
import java.util.Set;

import com.xsdq.polaris.domain.model.role.Role;
import com.xsdq.polaris.domain.model.role.RoleId;
import com.xsdq.polaris.domain.model.tenant.TenantId;
import com.xsdq.polaris.domain.repository.RoleRepository;

/**
 *
 * @author XiaoYu
 * @since 2026/9/18 15:25
 */
public class RoleDomainService {

	private final RoleRepository roleRepository;

	public RoleDomainService(RoleRepository roleRepository) {
		this.roleRepository = roleRepository;
	}

	public List<Role> listEffectiveRoles(TenantId tenantId, Set<RoleId> roleIds) {
		return roleRepository.findByIds(roleIds)
				.stream()
				.filter(role -> role.belongsTenant(tenantId))
				.filter(Role::isEnable)
				.toList();
	}

}
