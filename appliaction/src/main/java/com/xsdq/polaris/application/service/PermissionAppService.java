package com.xsdq.polaris.application.service;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.application.dto.PermissionDTO;
import com.xsdq.polaris.application.query.RetrievePermissionQuery;
import com.xsdq.polaris.domain.model.role.Permission;
import com.xsdq.polaris.domain.model.role.RoleId;
import com.xsdq.polaris.domain.service.RolePermissionDomainService;

import org.springframework.transaction.annotation.Transactional;

/**
 *
 * @author XiaoYu
 * @since 2026/9/14 16:09
 */
public class PermissionAppService {

	private final RolePermissionDomainService rolePermissionDomainService;

	public PermissionAppService(RolePermissionDomainService rolePermissionDomainService) {
		this.rolePermissionDomainService = rolePermissionDomainService;
	}

	@Transactional(readOnly = true)
	public Set<PermissionDTO> retrieveEffectivePermissions(RetrievePermissionQuery retrievePermissionQuery) {
		Set<RoleId> roleIds = retrievePermissionQuery.roleIds()
				.stream()
				.map(RoleId::of)
				.collect(Collectors.toSet());

		Collection<List<Permission>> permissions = rolePermissionDomainService.listEffectivePermissionsByRoleIds(roleIds).values();
		Set<PermissionDTO> permissionDTOs = new HashSet<>();
		for (List<Permission> permissionList : permissions) {
			Set<PermissionDTO> collect = permissionList.stream()
					.map(PermissionDTO::from)
					.collect(Collectors.toSet());

			permissionDTOs.addAll(collect);
		}
		return permissionDTOs;
	}

}
