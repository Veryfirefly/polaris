package com.xsdq.polaris.application.security;

import com.xsdq.polaris.domain.identity.model.user.UserId;

public interface OperatorContext {
  UserId currentId();

  /** 在读取待修改的授权快照前，锁定唯一的系统管理员行，串行化低频管理写入。 */
  void lockAdministration();
}
