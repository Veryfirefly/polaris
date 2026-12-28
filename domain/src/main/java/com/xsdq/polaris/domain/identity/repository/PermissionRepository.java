package com.xsdq.polaris.domain.identity.repository;


import com.xsdq.polaris.domain.identity.model.permission.Permission;
import com.xsdq.polaris.domain.identity.model.permission.PermissionEntity;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * @author XiaoYu
 * @since 2026/8/12 11:44
 */
public interface PermissionRepository {

  Optional<Permission> findById(PermissionId id);

  Optional<Permission> findByCode(PermissionEntity code);

  List<Permission> findByIds(Collection<PermissionId> ids);

  List<Permission> findAll();

  PermissionId save(Permission permission);

  void remove(Permission permission);
}
