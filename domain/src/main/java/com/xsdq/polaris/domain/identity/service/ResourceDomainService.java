package com.xsdq.polaris.domain.identity.service;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.domain.identity.model.resource.BackendResource;
import com.xsdq.polaris.domain.identity.model.resource.ResourceId;
import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.domain.identity.model.tenant.TenantId;
import com.xsdq.polaris.domain.identity.model.tenant.TenantMenu;
import com.xsdq.polaris.domain.identity.repository.ResourceRepository;
import com.xsdq.polaris.domain.identity.repository.RoleRepository;
import com.xsdq.polaris.domain.identity.repository.TenantMenuRepository;

/**
 *
 * @author XiaoYu
 * @since 2026/9/3 18:06
 */
public class ResourceDomainService {

	private final RoleRepository roleRepository;
	private final TenantMenuRepository tenantMenuRepository;
	private final ResourceRepository resourceRepository;

	public ResourceDomainService(RoleRepository roleRepository,
							 TenantMenuRepository tenantMenuRepository,
							 ResourceRepository resourceRepository) {
		this.roleRepository = roleRepository;
		this.tenantMenuRepository = tenantMenuRepository;
		this.resourceRepository = resourceRepository;
	}

	public List<BackendResource> listEffectiveBackendMenus(TenantId tenantId, Set<RoleId> roleIds) {
		Set<ResourceId> enabledResourceIds = tenantMenuRepository.findAllByTenantId(tenantId)
				.stream()
				.filter(TenantMenu::isEnabled)
				.map(TenantMenu::getMenuId)
				.collect(Collectors.toSet());

		if (enabledResourceIds.isEmpty())
			return Collections.emptyList();

		Set<ResourceId> effectiveResourceIds = roleIds.stream()
				.map(roleRepository::findById)
				.filter(Optional::isPresent)
				.map(Optional::get)
				.flatMap(role -> role.getMenuIds().stream())
				.filter(enabledResourceIds::contains)
				.collect(Collectors.toSet());

		return resourceRepository.findAllBackendResourcesByIds(effectiveResourceIds);
	}
}
