package com.xsdq.polaris.infrastructure.transaction;

import com.xsdq.polaris.infrastructure.mapper.RoleMapper;
import org.springframework.dao.support.DataAccessUtils;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdministrationLock {
  private final RoleMapper roles;

  public AdministrationLock(RoleMapper roles) {
    this.roles = roles;
  }

  /** 在当前事务内锁定管理写入的共同入口，缺少或存在多个管理员角色时拒绝继续。 */
  @Transactional(propagation = Propagation.MANDATORY)
  public void acquire() {
    DataAccessUtils.requiredSingleResult(roles.selectSystemAdminIdsForUpdate());
  }
}
