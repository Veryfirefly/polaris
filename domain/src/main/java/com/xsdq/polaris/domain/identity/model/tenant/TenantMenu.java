package com.xsdq.polaris.domain.identity.model.tenant;

import com.xsdq.polaris.common.annotation.LaterSupported;
import com.xsdq.polaris.domain.identity.model.BaseEntity;
import com.xsdq.polaris.domain.identity.model.resource.ResourceId;

import java.time.LocalDateTime;
import java.util.Objects;

@LaterSupported
public class TenantMenu extends BaseEntity {

    private final TenantId tenantId;
    private final ResourceId resourceId;
    private TenantMenuStatus status;

    TenantMenu(TenantId tenantId,
               ResourceId resourceId,
               TenantMenuStatus status,
               LocalDateTime createTime,
               LocalDateTime updateTime) {
        super(createTime, updateTime);
        this.tenantId = tenantId;
        this.resourceId = resourceId;
        this.status = status;
    }

    public void disable() {
        if (status == TenantMenuStatus.DISABLED)
            throw new IllegalStateException("租户下的该菜单已被禁用");

        status = TenantMenuStatus.DISABLED;
        markUpdated();
    }

    public void enable() {
        if (status == TenantMenuStatus.ENABLED)
            throw new IllegalStateException("租户下的该菜单已被启用");

        status = TenantMenuStatus.ENABLED;
        markUpdated();
    }

    public boolean isEnabled() {
        return status == TenantMenuStatus.ENABLED;
    }

    public TenantId getTenantId() {
        return tenantId;
    }

    public ResourceId getMenuId() {
        return resourceId;
    }

    public TenantMenuStatus getStatus() {
        return status;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        TenantMenu that = (TenantMenu) o;
        return Objects.equals(tenantId, that.tenantId) && Objects.equals(resourceId, that.resourceId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tenantId, resourceId, status);
    }

    public static TenantMenu create(TenantId tenantId, ResourceId resourceId, LocalDateTime createTime) {
        return new TenantMenu(tenantId, resourceId, TenantMenuStatus.ENABLED, createTime, createTime);
    }

    public static TenantMenu reconstitute(TenantId tenantId,
                                          ResourceId resourceId,
                                          TenantMenuStatus status,
                                          LocalDateTime createTime,
                                          LocalDateTime updateTime) {
        return new TenantMenu(tenantId, resourceId, status, createTime, updateTime);
    }
}
