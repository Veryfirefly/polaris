package com.xsdq.polaris.application.identity.dto.permission;

import java.util.Set;

public record GrantImpactDTO(long roleId, String roleName, Set<Long> permissionIds, String names) {}
