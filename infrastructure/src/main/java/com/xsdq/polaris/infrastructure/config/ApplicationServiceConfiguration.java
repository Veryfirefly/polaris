package com.xsdq.polaris.infrastructure.config;

import com.xsdq.polaris.application.service.AuthAppService;
import com.xsdq.polaris.application.service.AuthorizationAppService;
import com.xsdq.polaris.application.service.MenuAppService;
import com.xsdq.polaris.application.service.PermissionAppService;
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
			RolePermissionDomainService rolePermissionDomainService) {
		return new PermissionAppService(rolePermissionDomainService);
	}

	@Bean
	public AuthAppService authAppService(
			UserRepository userRepository, PermissionAppService permissionAppService) {
		return new AuthAppService(userRepository, permissionAppService);
	}

	@Bean
	public MenuAppService menuAppService(
			RoleRepository roleRepository, ResourceRepository resourceRepository) {
		return new MenuAppService(roleRepository, resourceRepository);
	}

	@Bean
	public AuthorizationAppService authorizationAppService(
			ResourceRepository resourceRepository, PermissionRepository permissionRepository) {
		return new AuthorizationAppService(resourceRepository, permissionRepository);
	}
}
