package com.xsdq.polaris.infrastructure.persistence.assembler;

import com.xsdq.polaris.domain.model.resource.ResourceId;
import com.xsdq.polaris.domain.model.role.*;
import com.xsdq.polaris.domain.model.tenant.TenantId;
import com.xsdq.polaris.infrastructure.persistence.RolePO;

import java.util.Set;
import java.util.stream.Collectors;

public class RoleAssembler {

    public static Role toDomain(RolePO rolePO, Set<Long> permissionIds, Set<Long> menuIds) {
        return Role.reconstitute(
                RoleId.of(rolePO.getId()),
                TenantId.of(rolePO.getTenantId()),
                rolePO.getName(),
                RoleEntity.of(rolePO.getEntity()),
                rolePO.getDescription(),
                RoleStatus.of(rolePO.getStatus()),
                permissionIds.stream()
                        .map(PermissionId::of)
                        .collect(Collectors.toSet()),
                menuIds.stream()
                        .map(ResourceId::of)
                        .collect(Collectors.toSet()),
                rolePO.getCreateTime(),
                rolePO.getUpdateTime());
    }

    public static RolePO toPO(Role role) {
        RolePO rolePO = new RolePO();
        rolePO.setId(role.getRoleId().value());
        rolePO.setTenantId(role.getTenantId().value());
        rolePO.setName(role.getName());
        rolePO.setEntity(role.getEntity().entity());
        rolePO.setDescription(role.getDescription());
        rolePO.setStatus(role.getStatus().getValue());
        rolePO.setCreateTime(role.getCreateTime());
        rolePO.setUpdateTime(role.getUpdateTime());
        return rolePO;
    }
}
