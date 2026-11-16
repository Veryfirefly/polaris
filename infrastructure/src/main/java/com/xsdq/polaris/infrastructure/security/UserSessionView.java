package com.xsdq.polaris.infrastructure.security;

/**
 * 在线会话的只读脱敏视图, 供查看在线用户等管理场景使用.
 *
 * <p>视图不携带任何可用于认证的凭证信息: 密码不落缓存, token一律不对外暴露,
 * {@link PolarisUserDetails} 仅在认证链路内部保持完整.
 *
 * @author XiaoYu
 * @since 2026/11/14 21:45
 */
public record UserSessionView(
		long userId,
		String account,
		String nickname,
		long loginTimeMs,
		long expireTimeMs,
		String ipAddress,
		String userAgent) {

	public static UserSessionView from(PolarisUserDetails userDetails) {
		return new UserSessionView(
				userDetails.getId(),
				userDetails.getAccount(),
				userDetails.getNickname(),
				userDetails.getLoginTimeMs(),
				userDetails.getExpireTimeMs(),
				userDetails.getIpAddress(),
				userDetails.getUserAgent());
	}
}
