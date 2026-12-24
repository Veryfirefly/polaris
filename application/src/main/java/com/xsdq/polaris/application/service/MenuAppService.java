package com.xsdq.polaris.application.service;

import com.xsdq.polaris.application.dto.MenuRouterDTO;
import com.xsdq.polaris.domain.model.role.*;
import com.xsdq.polaris.domain.policy.ResourceTree;
import com.xsdq.polaris.domain.repository.ResourceRepository;
import com.xsdq.polaris.domain.service.RolePermissionDomainService;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

public class MenuAppService {
  private final RolePermissionDomainService permissions;
  private final ResourceRepository resources;

  public MenuAppService(RolePermissionDomainService permissions, ResourceRepository resources) {
    this.permissions = permissions;
    this.resources = resources;
  }

  @Transactional(readOnly = true)
  public List<MenuRouterDTO> listEffectiveFrontendMenus(Set<RoleId> roleIds) {
    Set<PermissionId> granted = permissions.listEffectivePermissionsByRoleIds(roleIds).values().stream()
        .flatMap(Collection::stream).map(Permission::getId).collect(Collectors.toSet());
    return new ResourceTree(resources.findAll()).visible(granted).stream().map(MenuRouterDTO::from).toList();
  }
}
