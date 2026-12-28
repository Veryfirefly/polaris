package com.xsdq.polaris.application.identity.assembler;

import com.xsdq.polaris.application.identity.dto.menu.MenuRecordDTO;
import com.xsdq.polaris.application.identity.dto.permission.PermissionDTO;
import com.xsdq.polaris.application.identity.dto.permission.PermissionDefinitionDTO;
import com.xsdq.polaris.domain.identity.model.permission.Permission;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;

import java.util.List;
import java.util.stream.Collectors;

public final class PermissionAssembler {
    private PermissionAssembler() {}

    public static PermissionDTO toDTO(Permission permission) {
        return new PermissionDTO(
                permission.getId().value(),
                permission.getName(),
                permission.getEntity().entity(),
                permission.getDescription(),
                permission.getCreateTime(),
                permission.getUpdateTime());
    }

    public static PermissionDefinitionDTO toDefinitionDTO(
            Permission permission,
            List<MenuRecordDTO> apis,
            List<String> externalLinks,
            String module) {
        return new PermissionDefinitionDTO(
                permission.getId().value(),
                permission.getName(),
                permission.getEntity().entity(),
                permission.getDescription(),
                permission.isEnabled(),
                permission.isBuiltin(),
                permission.dependencies().stream()
                        .map(PermissionId::value)
                        .collect(Collectors.toSet()),
                apis,
                externalLinks,
                module,
                permission.getCreateTime(),
                permission.getUpdateTime());
    }
}
