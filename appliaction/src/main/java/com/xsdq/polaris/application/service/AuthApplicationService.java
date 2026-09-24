package com.xsdq.polaris.application.service;

import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.application.dto.UserDTO;
import com.xsdq.polaris.application.exception.BizException;
import com.xsdq.polaris.domain.model.role.Role;
import com.xsdq.polaris.domain.model.role.RoleId;
import com.xsdq.polaris.domain.model.tenant.Tenant;
import com.xsdq.polaris.domain.model.user.Account;
import com.xsdq.polaris.domain.model.user.User;
import com.xsdq.polaris.domain.repository.TenantRepository;
import com.xsdq.polaris.domain.repository.UserRepository;
import com.xsdq.polaris.domain.service.RoleDomainService;

import org.springframework.transaction.annotation.Transactional;

/**
 *
 * @author XiaoYu
 * @since 2026/9/14 16:24
 */
public class AuthApplicationService {

	private final TenantRepository tenantRepository;
	private final UserRepository userRepository;
	private final RoleDomainService roleDomainService;

	public AuthApplicationService(TenantRepository tenantRepository,
								  UserRepository userRepository,
								  RoleDomainService roleDomainService) {
		this.tenantRepository = tenantRepository;
		this.userRepository = userRepository;
		this.roleDomainService = roleDomainService;
	}

	@Transactional(readOnly = true)
	public UserDTO loadUserForAuth(Account account) {
		User user = userRepository.findByAccount(account)
				.orElseThrow(() -> new BizException("用户或密码错误"));

		Tenant tenant = tenantRepository.findById(user.getTenantId())
				.orElseThrow(() -> new BizException("租户不存在"));

		if (!user.isNormal()) {
			throw new BizException("用户已被禁止访问");
		}

		if (tenant.isExpired()) {
			throw new BizException("租户已过期");
		}
		else if (tenant.isFrozen()) {
			throw new BizException("租户已冻结");
		}
		else {
			Set<Long> roleIds = roleDomainService.listEffectiveRoles(user.getTenantId(), user.getRoleIds())
					.stream()
					.map(Role::getRoleId)
					.map(RoleId::value)
					.collect(Collectors.toSet());

			return new UserDTO(
					user.getUserId().value(),
					tenant.getId().value(),
					user.getAccount().value(),
					user.getPassword().encodedValue(),
					user.getNickname(),
					user.getEmail().address(),
					user.getContact(),
					user.getAddress(),
					user.getAvatar(),
					user.getStatus().getStatus(),
					roleIds,
					user.getCreateTime(),
					user.getUpdateTime()
			);
		}
	}

}
