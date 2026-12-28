package com.xsdq.polaris.infrastructure.persistence.assembler;

import com.xsdq.polaris.domain.identity.model.resource.ResourceId;
import com.xsdq.polaris.domain.identity.model.tenant.TenantId;
import com.xsdq.polaris.domain.identity.model.tenant.TenantMenu;
import com.xsdq.polaris.domain.identity.model.tenant.TenantMenuStatus;
import com.xsdq.polaris.infrastructure.persistence.TenantMenuPO;

/**
 *
 * @author XiaoYu
 * @since 2026/9/10 15:22
 */
public final class TenantMenuAssembler {

	public static TenantMenu toDomain(TenantMenuPO tenantMenuPO) {
		return TenantMenu.reconstitute(
				TenantId.of(tenantMenuPO.getTenantId()),
				ResourceId.of(tenantMenuPO.getMenuId()),
				TenantMenuStatus.of(tenantMenuPO.getStatus()),
				tenantMenuPO.getCreateTime(),
				tenantMenuPO.getUpdateTime()
		);
	}

	public static TenantMenuPO toPO(TenantMenu tenantMenu) {
		TenantMenuPO tenantMenuPO = new TenantMenuPO();
		tenantMenuPO.setTenantId(tenantMenu.getTenantId().value());
		tenantMenuPO.setMenuId(tenantMenu.getMenuId().value());
		tenantMenuPO.setStatus(tenantMenuPO.getStatus());
		tenantMenuPO.setCreateTime(tenantMenu.getCreateTime());
		tenantMenuPO.setUpdateTime(tenantMenu.getUpdateTime());
		return tenantMenuPO;
	}
}
