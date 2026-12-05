package com.xsdq.polaris.application.security;

/**
 * 用户会话吊销端口: 用户被冻结或删除时, 使已登录会话立即失效.
 *
 * @author XiaoYu
 * @since 2026/12/5 23:30
 */
public interface UserSessionRevoker {

	/**
	 * 吊销指定用户的登录会话.
	 *
	 * @param userId 用户id
	 */
	void revoke(long userId);
}
