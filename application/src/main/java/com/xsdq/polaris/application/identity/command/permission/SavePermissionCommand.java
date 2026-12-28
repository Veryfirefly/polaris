package com.xsdq.polaris.application.identity.command.permission;

import com.xsdq.polaris.application.identity.dto.permission.GrantImpactDTO;
import java.util.Set;

public record SavePermissionCommand(String name, String entity, String description, Set<Long> dependencyIds,
                                    Set<GrantImpactDTO> confirmedImpacts) {}
