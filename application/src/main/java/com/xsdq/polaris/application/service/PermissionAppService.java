package com.xsdq.polaris.application.service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.application.dto.PermissionDTO;
import com.xsdq.polaris.application.dto.RoleDTO;
import com.xsdq.polaris.application.query.RetrievePermissionQuery;
import com.xsdq.polaris.domain.model.role.Permission;
import com.xsdq.polaris.domain.model.role.RoleId;
import com.xsdq.polaris.domain.service.RolePermissionDomainService;

import org.springframework.transaction.annotation.Transactional;

/**
 * 权限读模型的应用服务: 负责查询给定角色集合下的有效角色与细粒度权限, 并组装为DTO.
 *
 * @author XiaoYu
 * @since 2026/9/14 16:09
 */
public class PermissionAppService {

	private final RolePermissionDomainService rolePermissionDomainService;

	public PermissionAppService(RolePermissionDomainService rolePermissionDomainService) {
		this.rolePermissionDomainService = rolePermissionDomainService;
	}

	/**
	 * 查询给定角色集合下已启用的角色及其已启用权限.
	 *
	 * @param roleIds 角色ID集合.
	 * @return 角色DTO集合(含各自的权限DTO).
	 */
	@Transactional(readOnly = true)
	public Set<RoleDTO> retrieveEffectiveRoles(Set<RoleId> roleIds) {
		return rolePermissionDomainService.listEffectivePermissionsByRoleIds(roleIds)
				.entrySet()
				.stream()
				.map(entry -> RoleDTO.from(entry.getKey(), toPermissionDTOs(entry.getValue())))
				.collect(Collectors.toSet());
	}

	/**
	 * 查询给定角色集合下所有已启用的权限(去重扁平化).
	 *
	 * @param retrievePermissionQuery 角色ID查询条件.
	 * @return 权限DTO集合.
	 */
	@Transactional(readOnly = true)
	public Set<PermissionDTO> retrieveEffectivePermissions(RetrievePermissionQuery retrievePermissionQuery) {
		Set<RoleId> roleIds = retrievePermissionQuery.roleIds()
				.stream()
				.map(RoleId::of)
				.collect(Collectors.toSet());

		return retrieveEffectiveRoles(roleIds)
				.stream()
				.flatMap(role -> role.permissions().stream())
				.collect(Collectors.toSet());
	}

	private static Set<PermissionDTO> toPermissionDTOs(List<Permission> permissions) {
		return permissions.stream()
				.map(PermissionDTO::from)
				.collect(Collectors.toSet());
	}
}
