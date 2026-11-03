package com.xsdq.polaris.domain.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.xsdq.polaris.common.annotation.LaterSupported;
import com.xsdq.polaris.domain.model.role.Role;
import com.xsdq.polaris.domain.model.role.RoleId;
import com.xsdq.polaris.domain.model.tenant.TenantId;

/**
 * @author XiaoYu
 * @since 2026/8/12 11:37
 */
public interface RoleRepository {

  /**
   * 通过指定的角色id查询相应的角色
   *
   * @param id RoleId
   * @return corresponding role
   */
  Optional<Role> findById(RoleId id);

  /**
   * 由于角色采用租户隔离，不同租户下的角色对于其它租户则是透明的。
   * 所以需要通过租户id查询当前租户下关联的角色集合。
   *
   * @param tenantId 租户id
   * @return corresponding roles
   */
  @LaterSupported
  List<Role> findAll(TenantId tenantId);

  List<Role> findByIds(Collection<RoleId> ids);

  void save(Role role);

  void remove(Role role);
}
