package com.xsdq.polaris.application.identity.assembler;

import com.xsdq.polaris.application.identity.dto.permission.PermissionDTO;
import com.xsdq.polaris.application.identity.dto.role.RoleDTO;
import com.xsdq.polaris.application.identity.dto.role.RoleRecordDTO;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.role.Role;

import java.util.Set;
import java.util.stream.Collectors;

public final class RoleAssembler {
    private RoleAssembler() {}

    public static RoleDTO toDTO(Role role, Set<PermissionDTO> permissions) {
        return new RoleDTO(
                role.getRoleId().value(),
                role.getName(),
                role.getEntity().entity(),
                role.getDescription(),
                role.getStatus().getValue(),
                role.isSystemAdmin(),
                permissions,
                role.getCreateTime(),
                role.getUpdateTime());
    }

    public static RoleRecordDTO toRecordDTO(
            Role role, long roleId, boolean manageable, boolean assignable) {
        Set<Long> permissionIds =
                role.getPermissionIds().stream()
                        .map(PermissionId::value)
                        .collect(Collectors.toSet());

        return new RoleRecordDTO(
                roleId,
                role.getName(),
                role.getEntity().entity(),
                role.getDescription(),
                role.getStatus().getValue(),
                permissionIds,
                role.isSystemAdmin(),
                manageable,
                assignable,
                role.getCreateTime(),
                role.getUpdateTime());
    }
}
