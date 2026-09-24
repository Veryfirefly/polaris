package com.xsdq.polaris.domain.service;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.domain.model.menu.BackendMenu;
import com.xsdq.polaris.domain.model.menu.MenuId;
import com.xsdq.polaris.domain.model.role.RoleId;
import com.xsdq.polaris.domain.model.tenant.TenantId;
import com.xsdq.polaris.domain.model.tenant.TenantMenu;
import com.xsdq.polaris.domain.repository.MenuRepository;
import com.xsdq.polaris.domain.repository.RoleRepository;
import com.xsdq.polaris.domain.repository.TenantMenuRepository;

/**
 *
 * @author XiaoYu
 * @since 2026/9/3 18:06
 */
public class MenuDomainService {

	private final RoleRepository roleRepository;
	private final TenantMenuRepository tenantMenuRepository;
	private final MenuRepository menuRepository;

	public MenuDomainService(RoleRepository roleRepository,
							 TenantMenuRepository tenantMenuRepository,
							 MenuRepository menuRepository) {
		this.roleRepository = roleRepository;
		this.tenantMenuRepository = tenantMenuRepository;
		this.menuRepository = menuRepository;
	}

	public List<BackendMenu> listEffectiveBackendMenus(TenantId tenantId, Set<RoleId> roleIds) {
		Set<MenuId> enabledMenuIds = tenantMenuRepository.findAllByTenantId(tenantId)
				.stream()
				.filter(TenantMenu::isEnabled)
				.map(TenantMenu::getMenuId)
				.collect(Collectors.toSet());

		if (enabledMenuIds.isEmpty())
			return Collections.emptyList();

		Set<MenuId> effectiveMenuIds = roleIds.stream()
				.map(roleRepository::findById)
				.filter(Optional::isPresent)
				.map(Optional::get)
				.flatMap(role -> role.getMenuIds().stream())
				.filter(enabledMenuIds::contains)
				.collect(Collectors.toSet());

		return menuRepository.findAllBackendMenusByIds(effectiveMenuIds);
	}
}
