package com.xsdq.polaris.domain.repository;

import java.util.List;
import java.util.Optional;

import com.xsdq.polaris.domain.model.menu.MenuId;
import com.xsdq.polaris.domain.model.tenant.TenantId;
import com.xsdq.polaris.domain.model.tenant.TenantMenu;

/**
 *
 * @author XiaoYu
 * @since 2026/9/1 16:35
 */
public interface TenantMenuRepository {

	Optional<TenantMenu> findById(TenantId tenantId, MenuId menuId);

	List<TenantMenu> findAllByTenantId(TenantId tenantId);

	void save(TenantMenu tenantMenu);

	void remove(TenantMenu tenantMenu);
}
