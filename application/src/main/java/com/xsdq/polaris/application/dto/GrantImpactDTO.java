package com.xsdq.polaris.application.dto;

import java.util.Set;

public record GrantImpactDTO(long roleId, String roleName, Set<Long> permissionIds, String names) {}
