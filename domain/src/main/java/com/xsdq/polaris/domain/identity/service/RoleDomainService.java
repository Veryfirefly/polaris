package com.xsdq.polaris.domain.identity.service;

import java.util.List;
import java.util.Set;

import com.xsdq.polaris.domain.identity.model.role.Role;
import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.domain.identity.repository.RoleRepository;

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

	public List<Role> listEffectiveRoles(Set<RoleId> roleIds) {
		return roleRepository.findByIds(roleIds)
				.stream()
				.filter(Role::isEnable)
				.toList();
	}

}
