package com.xsdq.polaris.infrastructure.cache;

import java.time.LocalDateTime;
import java.util.Set;

import lombok.Builder;
import lombok.Data;

/**
 *
 * @author XiaoYu
 * @since 2026/9/11 11:35
 */
@Data
@Builder
public class UserCO implements CacheAbility {

	private long id;
	private long tenantId;
	private String nickname;
	private String account;
	private String password;
	private short status;
	private String email;
	private String contact;
	private String address;
	private String avatar;
	private String userAgent;
	private String ip;
	private String identity;
	private String token;
	private long loginTimeMs;
	private long tokenExpireMs;
	private long createBy;
	private long updateBy;
	private LocalDateTime createTime;
	private LocalDateTime updateTime;
	private Set<Long> roles;

}
