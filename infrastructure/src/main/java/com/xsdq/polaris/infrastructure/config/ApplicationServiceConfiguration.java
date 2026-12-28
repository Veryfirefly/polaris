package com.xsdq.polaris.infrastructure.config;

import com.xsdq.polaris.application.audit.port.LoginLogReader;
import com.xsdq.polaris.application.audit.port.OperationLogReader;
import com.xsdq.polaris.application.audit.service.AuditQueryAppService;
import com.xsdq.polaris.application.identity.port.ApiPatternPolicy;
import com.xsdq.polaris.application.identity.port.PasswordEncryptor;
import com.xsdq.polaris.application.identity.port.SessionCleanup;
import com.xsdq.polaris.application.identity.port.UserSessionRevoker;
import com.xsdq.polaris.application.identity.service.AuthAppService;
import com.xsdq.polaris.application.identity.service.AuthorizationAppService;
import com.xsdq.polaris.application.identity.service.ManagementAccess;
import com.xsdq.polaris.application.identity.service.MenuAppService;
import com.xsdq.polaris.application.identity.service.MenuManagementAppService;
import com.xsdq.polaris.application.identity.service.PermissionAppService;
import com.xsdq.polaris.application.identity.service.PermissionManagementAppService;
import com.xsdq.polaris.application.identity.service.RoleAppService;
import com.xsdq.polaris.application.identity.service.SessionAppService;
import com.xsdq.polaris.application.identity.service.UserAppService;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.domain.identity.repository.PermissionRepository;
import com.xsdq.polaris.domain.identity.repository.ResourceRepository;
import com.xsdq.polaris.domain.identity.repository.RoleRepository;
import com.xsdq.polaris.domain.identity.repository.UserRepository;
import com.xsdq.polaris.domain.identity.service.RoleDomainService;
import com.xsdq.polaris.domain.identity.service.RolePermissionDomainService;
import com.xsdq.polaris.infrastructure.cache.UserDetailsCache;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 应用层与领域服务的装配: 应用模块不依赖Spring上下文, 由基础设施层统一提供Bean定义.
 *
 * @author XiaoYu
 * @since 2026/12/2 23:05
 */
@Configuration
public class ApplicationServiceConfiguration {

	@Bean
	public AuditQueryAppService auditQueryService(LoginLogReader logins, OperationLogReader operations) {
		return new AuditQueryAppService(logins, operations);
	}

	@Bean
	public RoleDomainService roleDomainService(RoleRepository roleRepository) {
		return new RoleDomainService(roleRepository);
	}

	@Bean
	public RolePermissionDomainService rolePermissionDomainService(
			RoleDomainService roleDomainService, PermissionRepository permissionRepository) {
		return new RolePermissionDomainService(roleDomainService, permissionRepository);
	}

	@Bean
	public PermissionAppService permissionAppService(
			RolePermissionDomainService rolePermissionDomainService,
			PermissionRepository permissionRepository) {
		return new PermissionAppService(rolePermissionDomainService, permissionRepository);
	}

	@Bean
	public SessionAppService sessionAppService(UserRepository users, SessionCleanup cleanup, UserDetailsCache cache) {
		return new SessionAppService(users, cleanup, (id, version) -> {
			var details = cache.find(id, version);
			return details != null && !details.isExpired() && details.getId() == id
					&& details.getSessionVersion() == version && details.getSessionId() != null;
		});
	}

	@Bean
	public UserAppService userAppService(
			UserRepository userRepository,
			RoleRepository roleRepository,
			PasswordEncryptor passwordEncryptor,
			UserSessionRevoker userSessionRevoker, ManagementAccess access) {
		return new UserAppService(userRepository, roleRepository, passwordEncryptor, userSessionRevoker, access);
	}

	@Bean
	public RoleAppService roleAppService(RoleRepository roleRepository, ManagementAccess access, PermissionRepository permissions) {
		return new RoleAppService(roleRepository, access, permissions);
	}

	@Bean
	public AuthAppService authAppService(
			UserRepository userRepository, PermissionAppService permissionAppService) {
		return new AuthAppService(userRepository, permissionAppService);
	}

	@Bean
	public MenuAppService menuAppService(
			RolePermissionDomainService permissions, ResourceRepository resources) {
		return new MenuAppService(permissions, resources);
	}

	@Bean
	public AuthorizationAppService authorizationAppService(
			ResourceRepository resourceRepository, PermissionRepository permissionRepository) {
		return new AuthorizationAppService(resourceRepository, permissionRepository);
	}

	@Bean
	public ManagementAccess managementAccess(OperatorContext operator, UserRepository users,
			RoleRepository roles, PermissionRepository permissions) {
		return new ManagementAccess(operator, users, roles, permissions);
	}

	@Bean
	public PermissionManagementAppService permissionManagementService(PermissionRepository permissions,
			ResourceRepository resources, RoleRepository roles, ManagementAccess access) {
		return new PermissionManagementAppService(permissions, resources, roles, access);
	}

	@Bean
	public MenuManagementAppService menuManagementService(ResourceRepository resources,
			PermissionRepository permissions, ManagementAccess access, ApiPatternPolicy patterns) {
		return new MenuManagementAppService(resources, permissions, access, patterns);
	}
}
