package com.xsdq.polaris.infrastructure.persistence.assembler;

import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.permission.PermissionStatus;
import com.xsdq.polaris.domain.identity.model.tenant.TenantPermission;
import com.xsdq.polaris.domain.identity.model.tenant.TenantId;
import com.xsdq.polaris.infrastructure.persistence.TenantPermissionPO;

/**
 *
 * @author XiaoYu
 * @since 2026/9/7 15:39
 */
public class TenantPermissionAssembler {

	public static TenantPermission toDomain(TenantPermissionPO tenantPermissionPO) {
		return TenantPermission.reconstitute(
				TenantId.of(tenantPermissionPO.getTenantId()),
				PermissionId.of(tenantPermissionPO.getPermissionId()),
				PermissionStatus.of(tenantPermissionPO.getStatus()),
				tenantPermissionPO.getCreateTime(),
				tenantPermissionPO.getUpdateTime()
		);
	}

	public static TenantPermissionPO toPO(TenantPermission tenantPermission) {
		TenantPermissionPO tenantPermissionPO = new TenantPermissionPO();
		tenantPermissionPO.setTenantId(tenantPermission.getTenantId().value());
		tenantPermissionPO.setPermissionId(tenantPermission.getPermissionId().value());
		tenantPermissionPO.setStatus(tenantPermission.getStatus().getStatus());
		tenantPermissionPO.setCreateTime(tenantPermission.getCreateTime());
		tenantPermissionPO.setUpdateTime(tenantPermission.getUpdateTime());
		return tenantPermissionPO;
	}
}
