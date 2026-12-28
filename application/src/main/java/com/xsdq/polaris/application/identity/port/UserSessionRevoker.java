package com.xsdq.polaris.application.identity.port;

import com.xsdq.polaris.domain.identity.model.user.User;

public interface UserSessionRevoker {
  /** 在冻结或删除的同一事务内撤销旧版本，提交后仅清理该版本。 */
  void revoke(User user);
}
