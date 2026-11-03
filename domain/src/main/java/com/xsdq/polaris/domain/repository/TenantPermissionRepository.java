package com.xsdq.polaris.domain.repository;

import java.util.List;
import java.util.Optional;

import com.xsdq.polaris.common.annotation.LaterSupported;
import com.xsdq.polaris.domain.model.role.PermissionId;
import com.xsdq.polaris.domain.model.role.TenantPermission;
import com.xsdq.polaris.domain.model.tenant.TenantId;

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
