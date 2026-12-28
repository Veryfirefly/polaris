package com.xsdq.polaris.domain.identity.model.tenant;

import com.xsdq.polaris.common.annotation.LaterSupported;

@LaterSupported
public enum TenantMenuStatus {
    DISABLED((short) 0),
    ENABLED((short) 1);

    private final short status;

    TenantMenuStatus(short status) {
        this.status = status;
    }

    public short status() {
        return status;
    }

    public static TenantMenuStatus of(short status) {
        for (TenantMenuStatus tenantMenuStatus : values()) {
            if (tenantMenuStatus.status == status)
                return tenantMenuStatus;
        }
        return null;
    }
}
