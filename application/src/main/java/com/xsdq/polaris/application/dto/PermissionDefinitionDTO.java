package com.xsdq.polaris.application.dto;

import com.xsdq.polaris.domain.model.role.Permission;
import com.xsdq.polaris.domain.model.role.PermissionId;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public record PermissionDefinitionDTO(long id, String name, String entity, String description,
                                      boolean enabled, boolean builtin, Set<Long> dependencyIds,
                                      List<MenuRecordDTO> apis, List<String> externalLinks, String module,
                                      LocalDateTime createTime, LocalDateTime updateTime) {
  public static PermissionDefinitionDTO from(Permission permission, List<MenuRecordDTO> apis,
                                             List<String> externalLinks, String module) {
    return new PermissionDefinitionDTO(permission.getId().value(), permission.getName(),
        permission.getEntity().entity(), permission.getDescription(), permission.isEnabled(),
        permission.isBuiltin(), permission.dependencies().stream().map(PermissionId::value)
        .collect(Collectors.toSet()), apis, externalLinks, module, permission.getCreateTime(), permission.getUpdateTime());
  }
}
