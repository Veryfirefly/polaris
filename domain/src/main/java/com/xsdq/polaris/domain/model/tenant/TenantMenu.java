package com.xsdq.polaris.domain.model.tenant;

import com.xsdq.polaris.domain.BaseEntity;
import com.xsdq.polaris.domain.model.menu.MenuId;

import java.time.LocalDateTime;
import java.util.Objects;

public class TenantMenu extends BaseEntity {

    private final TenantId tenantId;
    private final MenuId menuId;
    private TenantMenuStatus status;

    TenantMenu(TenantId tenantId,
               MenuId menuId,
               TenantMenuStatus status,
               LocalDateTime createTime,
               LocalDateTime updateTime) {
        this.tenantId = tenantId;
        this.menuId = menuId;
        this.status = status;
        super(createTime, updateTime);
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

    public MenuId getMenuId() {
        return menuId;
    }

    public TenantMenuStatus getStatus() {
        return status;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        TenantMenu that = (TenantMenu) o;
        return Objects.equals(tenantId, that.tenantId) && Objects.equals(menuId, that.menuId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tenantId, menuId, status);
    }

    public static TenantMenu create(TenantId tenantId, MenuId menuId, LocalDateTime createTime) {
        return new TenantMenu(tenantId, menuId, TenantMenuStatus.ENABLED, createTime, createTime);
    }

    public static TenantMenu reconstitute(TenantId tenantId,
                                          MenuId menuId,
                                          TenantMenuStatus status,
                                          LocalDateTime createTime,
                                          LocalDateTime updateTime) {
        return new TenantMenu(tenantId, menuId, status, createTime, updateTime);
    }
}
