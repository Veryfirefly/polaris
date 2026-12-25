package com.xsdq.polaris.application.service;

import com.xsdq.polaris.application.security.SessionCleanup;
import com.xsdq.polaris.application.security.UserSessionRevoker;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.domain.model.user.User;
import com.xsdq.polaris.domain.model.user.UserId;
import com.xsdq.polaris.domain.repository.UserRepository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

public class SessionAppService implements UserSessionRevoker {
  private final UserRepository users;
  private final SessionCleanup cleanup;

  public SessionAppService(UserRepository users, SessionCleanup cleanup) {
    this.users = users;
    this.cleanup = cleanup;
  }

  /** 密码验证后再核对版本，只有成功取得本次版本的登录才能激活候选会话。 */
  @WriteTransaction
  public void login(long userId, long expected, Runnable activate) {
    User user = users.findById(UserId.of(userId))
        .filter(u -> u.isNormal() && u.getSessionVersion() == expected)
        .orElseThrow(SessionAppService::stale);
    if (!advance(user)) throw stale();
    activate.run();
  }

  @WriteTransaction
  public void logout(long userId, long expected) {
    users.findById(UserId.of(userId)).filter(u -> u.isNormal() && u.getSessionVersion() == expected)
        .ifPresent(this::advance);
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public void revoke(User user) {
    if (!advance(user)) {
      throw new BizException(BizCode.BAD_REQUEST, "目标用户的会话状态已变化，请刷新后重试");
    }
  }

  private boolean advance(User user) {
    long previous = user.getSessionVersion();
    user.invalidateSessions();
    if (!users.advanceSessionVersion(user)) return false;
    if (previous > 0) cleanup.session(user.getUserId().value(), previous);
    return true;
  }

  private static BizException stale() {
    return new BizException(BizCode.UNAUTHORIZED, "会话状态已变化，请重试");
  }
}
