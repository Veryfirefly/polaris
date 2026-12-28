package com.xsdq.polaris.domain.identity.repository;

import java.util.List;
import java.util.Optional;

import com.xsdq.polaris.common.annotation.LaterSupported;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.tenant.TenantPermission;
import com.xsdq.polaris.domain.identity.model.tenant.TenantId;

/**
 *
 * @author XiaoYu
 * @since 2026/9/3 12:10
 */
@LaterSupported
public interface TenantPermissionRepository {

	Optional<TenantPermission> findById(TenantId tenantId, PermissionId permissionId);

	List<TenantPermission> findAllByTenantId(TenantId tenantId);

	void save(TenantPermission tenantPermission);

	void remove(TenantPermission tenantPermission);
}
