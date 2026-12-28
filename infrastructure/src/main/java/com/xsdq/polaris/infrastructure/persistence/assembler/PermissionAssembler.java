package com.xsdq.polaris.infrastructure.persistence.assembler;

import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.domain.identity.model.permission.Permission;
import com.xsdq.polaris.domain.identity.model.permission.PermissionEntity;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.permission.PermissionStatus;
import com.xsdq.polaris.infrastructure.persistence.PermissionPO;

public class PermissionAssembler {

    public static Permission toDomain(PermissionPO permissionPO, Set<Long> dependencies) {
        return Permission.reconstitute(
                PermissionId.of(permissionPO.getId()),
                permissionPO.getName(),
                PermissionEntity.of(permissionPO.getCode()),
                permissionPO.getDescription(),
                PermissionStatus.of(permissionPO.getStatus()),
                permissionPO.getCreateTime(),
                permissionPO.getUpdateTime(),
                dependencies.stream().map(PermissionId::of).collect(Collectors.toSet()),
                Boolean.TRUE.equals(permissionPO.getBuiltin()));
    }

    public static PermissionPO toPO(Permission permission) {
        PermissionPO po = new PermissionPO();
        if (permission.getId().value() > 0) po.setId(permission.getId().value());
        po.setName(permission.getName());
        po.setCode(permission.getEntity().entity());
        po.setDescription(permission.getDescription());
        po.setStatus(permission.getStatus().getStatus());
        po.setCreateTime(permission.getCreateTime());
        po.setUpdateTime(permission.getUpdateTime());
        return po;
    }
}
