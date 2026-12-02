package com.xsdq.polaris.console.web;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.xsdq.polaris.infrastructure.security.GeneratedToken;

/**
 * 登录响应: 单 access token(本版本不提供 refresh token).
 *
 * <p>字段命名对齐 OAuth2 的token响应约定, 由前端读取使用.
 *
 * @param accessToken 访问令牌
 * @param expiresIn 令牌有效期(秒)
 * @param tokenType 令牌类型, 固定为 Bearer
 * @author XiaoYu
 * @since 2026/12/2 23:01
 */
public record LoginResponse(
		@JsonProperty("access_token") String accessToken,
		@JsonProperty("expires_in") long expiresIn,
		@JsonProperty("token_type") String tokenType) {

	public static LoginResponse of(GeneratedToken generatedToken) {
		return new LoginResponse(
				generatedToken.token(),
				generatedToken.timeToLiveMs() / 1000,
				"Bearer");
	}
}
