package com.xsdq.polaris.domain.identity.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.xsdq.polaris.common.annotation.LaterSupported;
import com.xsdq.polaris.common.response.PageData;
import com.xsdq.polaris.domain.identity.model.role.Role;
import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.domain.identity.model.tenant.TenantId;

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
   * 分页查询角色(本版本不区分租户).
   *
   * @param keyword 角色名称/标识关键字, 可为空
   * @param page 页码(从1开始)
   * @param size 每页数量
   * @return 分页结果
   */
  PageData<Role> findPage(String keyword, int page, int size);

  /**
   * 查询全部角色(本版本不区分租户).
   *
   * @return 角色集合
   */
  List<Role> findAll();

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

  /**
   * 保存角色; 新建角色时由持久化层生成主键.
   *
   * @param role 角色
   * @return 角色id
   */
  RoleId save(Role role);

  void remove(Role role);
}
