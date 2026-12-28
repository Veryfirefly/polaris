package com.xsdq.polaris.application.identity.service;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.identity.port.SessionPresence;
import com.xsdq.polaris.application.identity.port.SessionCleanup;
import com.xsdq.polaris.application.identity.port.UserSessionRevoker;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.domain.identity.model.user.User;
import com.xsdq.polaris.domain.identity.model.user.UserId;
import com.xsdq.polaris.domain.identity.repository.UserRepository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

public class SessionAppService implements UserSessionRevoker {
  private final UserRepository users;
  private final SessionCleanup cleanup;
  private final SessionPresence presence;

  public SessionAppService(UserRepository users, SessionCleanup cleanup, SessionPresence presence) {
    this.presence = presence;
    this.users = users;
    this.cleanup = cleanup;
  }

  /** 密码验证后再核对版本，只有成功取得本次版本的登录才能激活候选会话。 */
  @WriteTransaction
  public void login(long userId, long expected, Runnable activate) {
    User user = users.findById(UserId.of(userId))
        .filter(u -> u.isNormal() && u.getSessionVersion() == expected)
        .orElseThrow(SessionAppService::stale);
    String state = presenceOf(user);
    if (!advance(user)) throw stale();
    activate.run();
    if ("ACTIVE".equals(state)) record(user, "SESSION_REPLACED", state);
    record(user, "LOGIN_SUCCESS", state);
  }

  @WriteTransaction
  public void logout(long userId, long expected) {
    users.findById(UserId.of(userId)).filter(u -> u.isNormal() && u.getSessionVersion() == expected)
        .filter(this::advance).ifPresent(user -> record(user, "LOGOUT", null));
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public void revoke(User user) {
    String state = presenceOf(user);
    if (!advance(user)) {
      throw new BizException(BizCode.BAD_REQUEST, "目标用户的会话状态已变化，请刷新后重试");
    }
    record(user, "ACTIVE".equals(state) ? "FORCED_LOGOUT" : null, state);
  }

  private String presenceOf(User user) {
    if (user.getSessionVersion() == 0) return "ABSENT";
    try {
      return presence.active(user.getUserId().value(), user.getSessionVersion()) ? "ACTIVE" : "ABSENT";
    } catch (RuntimeException unavailable) {
      return "UNKNOWN";
    }
  }

  private void record(User user, String type, String state) {
    AuditFacts.session(type, user.getUserId().value(), user.getAccount().value(), state);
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
