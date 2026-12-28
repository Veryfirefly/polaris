package com.xsdq.polaris.domain.identity.repository;

import java.util.List;
import java.util.Optional;

import com.xsdq.polaris.common.annotation.LaterSupported;
import com.xsdq.polaris.domain.identity.model.resource.ResourceId;
import com.xsdq.polaris.domain.identity.model.tenant.TenantId;
import com.xsdq.polaris.domain.identity.model.tenant.TenantMenu;

/**
 *
 * @author XiaoYu
 * @since 2026/9/1 16:35
 */
@LaterSupported
public interface TenantMenuRepository {

	Optional<TenantMenu> findById(TenantId tenantId, ResourceId resourceId);

	List<TenantMenu> findAllByTenantId(TenantId tenantId);

	void save(TenantMenu tenantMenu);

	void remove(TenantMenu tenantMenu);
}
