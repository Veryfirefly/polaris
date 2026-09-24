package com.xsdq.polaris.application.dto;

import java.time.LocalDateTime;
import java.util.Set;

import com.xsdq.polaris.domain.model.tenant.TenantId;
import com.xsdq.polaris.domain.model.user.Account;
import com.xsdq.polaris.domain.model.user.Password;
import com.xsdq.polaris.domain.model.user.UserId;

/**
 *
 * @author XiaoYu
 * @since 2026/9/16 11:19
 */
public record UserDTO(Long userId,
					  Long tenantId,
					  String account,
					  String password,
					  String nickname,
					  String email,
					  String contact,
					  String address,
					  String avatar,
					  Short status,
					  Set<Long> roleIds,
					  LocalDateTime createTime,
					  LocalDateTime updateTime) {
}
