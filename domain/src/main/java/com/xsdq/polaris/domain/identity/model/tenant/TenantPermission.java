package com.xsdq.polaris.domain.identity.model.tenant;

import java.time.LocalDateTime;
import java.util.Objects;

import com.xsdq.polaris.common.annotation.LaterSupported;
import com.xsdq.polaris.domain.identity.model.BaseEntity;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.permission.PermissionStatus;

/**
 *
 * @author XiaoYu
 * @since 2026/9/3 11:12
 */
@LaterSupported
public class TenantPermission extends BaseEntity {

	private final TenantId tenantId;
	private final PermissionId permissionId;
	private PermissionStatus status;

	TenantPermission(TenantId tenantId,
					 PermissionId permissionId,
					 PermissionStatus status,
					 LocalDateTime createTime,
					 LocalDateTime updateTime) {
		super(createTime, updateTime);
		this.tenantId = tenantId;
		this.permissionId = permissionId;
		this.status = status;
	}

	public void disable() {
		if (status == PermissionStatus.DISABLED)
			throw new IllegalStateException("该权限状态已为禁用状态");

		this.status = PermissionStatus.DISABLED;
		markUpdated();
	}

	public void enable() {
		if (status == PermissionStatus.ENABLED)
			throw new IllegalStateException("该权限状态已为启用状态");

		this.status = PermissionStatus.ENABLED;
		markUpdated();
	}

	public boolean isEnabled() {
		return status == PermissionStatus.ENABLED;
	}

	public TenantId getTenantId() {
		return tenantId;
	}

	public PermissionStatus getStatus() {
		return status;
	}

	public PermissionId getPermissionId() {
		return permissionId;
	}

	@Override
	public boolean equals(Object o) {
		if (o == null || getClass() != o.getClass()) return false;
		TenantPermission that = (TenantPermission) o;
		return Objects.equals(tenantId, that.tenantId) && Objects.equals(permissionId, that.permissionId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(tenantId, permissionId);
	}

	public static TenantPermission create(TenantId tenantId, PermissionId permissionId, LocalDateTime createTime) {
		return new TenantPermission(
				Objects.requireNonNull(tenantId, "租户分配权限时, 租户ID不能为空"),
				Objects.requireNonNull(permissionId, "租户分配权限时, 权限ID不能为空"),
				PermissionStatus.ENABLED,
				createTime,
				createTime
		);
	}

	public static TenantPermission reconstitute(TenantId tenantId,
												PermissionId permissionId,
												PermissionStatus status,
												LocalDateTime createTime,
												LocalDateTime updateTime) {
		return new TenantPermission(tenantId, permissionId, status, createTime, updateTime);
	}
}
