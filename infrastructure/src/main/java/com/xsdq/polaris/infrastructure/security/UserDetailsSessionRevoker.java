package com.xsdq.polaris.infrastructure.security;

import com.xsdq.polaris.infrastructure.repository.cache.AfterCommit;
import com.xsdq.polaris.application.security.UserSessionRevoker;
import com.xsdq.polaris.infrastructure.cache.UserDetailsCache;

/**
 * 基于 UserDetails 缓存的会话吊销实现: 删除会话哈希与 token 索引.
 *
 * @author XiaoYu
 * @since 2026/12/5 23:31
 */
public class UserDetailsSessionRevoker implements UserSessionRevoker {

	private final UserDetailsCache userDetailsCache;

	public UserDetailsSessionRevoker(UserDetailsCache userDetailsCache) {
		this.userDetailsCache = userDetailsCache;
	}

	@Override
	public void revoke(long userId) {
		AfterCommit.run(() -> userDetailsCache.evict(userId));
	}
}
