package com.xsdq.polaris.application.identity.dto.permission;

import com.xsdq.polaris.application.identity.dto.menu.MenuRecordDTO;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public record PermissionDefinitionDTO(long id, String name, String entity, String description,
                                      boolean enabled, boolean builtin, Set<Long> dependencyIds,
                                      List<MenuRecordDTO> apis, List<String> externalLinks, String module,
                                      LocalDateTime createTime, LocalDateTime updateTime) {}
