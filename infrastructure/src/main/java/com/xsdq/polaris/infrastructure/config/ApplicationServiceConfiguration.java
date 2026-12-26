package com.xsdq.polaris.infrastructure.config;

import com.xsdq.polaris.application.security.PasswordEncryptor;
import com.xsdq.polaris.application.security.ApiPatternPolicy;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.application.service.ManagementAccess;
import com.xsdq.polaris.application.service.MenuManagementService;
import com.xsdq.polaris.application.service.PermissionManagementService;
import com.xsdq.polaris.application.security.UserSessionRevoker;
import com.xsdq.polaris.application.audit.AuditLogReader;
import com.xsdq.polaris.application.audit.AuditQueryService;
import com.xsdq.polaris.infrastructure.cache.UserDetailsCache;
import com.xsdq.polaris.application.service.AuthAppService;
import com.xsdq.polaris.application.service.AuthorizationAppService;
import com.xsdq.polaris.application.service.MenuAppService;
import com.xsdq.polaris.application.service.PermissionAppService;
import com.xsdq.polaris.application.service.RoleAppService;
import com.xsdq.polaris.application.service.UserAppService;
import com.xsdq.polaris.application.security.SessionCleanup;
import com.xsdq.polaris.application.service.SessionAppService;
import com.xsdq.polaris.domain.repository.PermissionRepository;
import com.xsdq.polaris.domain.repository.ResourceRepository;
import com.xsdq.polaris.domain.repository.RoleRepository;
import com.xsdq.polaris.domain.repository.UserRepository;
import com.xsdq.polaris.domain.service.RoleDomainService;
import com.xsdq.polaris.domain.service.RolePermissionDomainService;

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
	public AuditQueryService auditQueryService(AuditLogReader reader) {
		return new AuditQueryService(reader);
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
	public PermissionManagementService permissionManagementService(PermissionRepository permissions,
			ResourceRepository resources, RoleRepository roles, ManagementAccess access) {
		return new PermissionManagementService(permissions, resources, roles, access);
	}

	@Bean
	public MenuManagementService menuManagementService(ResourceRepository resources,
			PermissionRepository permissions, ManagementAccess access, ApiPatternPolicy patterns) {
		return new MenuManagementService(resources, permissions, access, patterns);
	}
}
