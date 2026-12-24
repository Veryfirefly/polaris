package com.xsdq.polaris.application.command;

import com.xsdq.polaris.application.dto.GrantImpactDTO;
import java.util.Set;

public record SavePermissionCommand(String name, String entity, String description, Set<Long> dependencyIds,
                                    Set<GrantImpactDTO> confirmedImpacts) {}
