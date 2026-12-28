package com.xsdq.polaris.application.identity.service;

import com.xsdq.polaris.application.identity.assembler.MenuAssembler;
import com.xsdq.polaris.application.identity.dto.menu.MenuRouterDTO;
import com.xsdq.polaris.application.transaction.ReadTransaction;
import com.xsdq.polaris.domain.identity.model.permission.Permission;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.domain.identity.policy.ResourceTree;
import com.xsdq.polaris.domain.identity.repository.ResourceRepository;
import com.xsdq.polaris.domain.identity.service.RolePermissionDomainService;

import java.util.*;
import java.util.stream.Collectors;

public class MenuAppService {
  private final RolePermissionDomainService permissions;
  private final ResourceRepository resources;

  public MenuAppService(RolePermissionDomainService permissions, ResourceRepository resources) {
    this.permissions = permissions;
    this.resources = resources;
  }

  @ReadTransaction
  public List<MenuRouterDTO> listEffectiveFrontendMenus(Set<RoleId> roleIds) {
    Set<PermissionId> granted = permissions.listEffectivePermissionsByRoleIds(roleIds).values().stream()
        .flatMap(Collection::stream).map(Permission::getId).collect(Collectors.toSet());
    return new ResourceTree(resources.findAll()).visible(granted).stream().map(MenuAssembler::toRouterDTO).toList();
  }
}
