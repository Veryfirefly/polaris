package com.xsdq.polaris.application.service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.application.dto.ApiPermissionDTO;
import com.xsdq.polaris.domain.model.resource.BackendResource;
import com.xsdq.polaris.domain.model.resource.Resource;
import com.xsdq.polaris.domain.model.role.Permission;
import com.xsdq.polaris.domain.model.role.PermissionId;
import com.xsdq.polaris.domain.repository.PermissionRepository;
import com.xsdq.polaris.domain.repository.ResourceRepository;

import org.springframework.transaction.annotation.Transactional;

/**
 * 授权决策的应用服务: 提供"接口路径 + 请求方法 -> 所需权限码"的只读读模型.
 *
 * <p>接口与权限的关联来自菜单资源(API类型菜单的url/method与permission_id),
 * 已禁用的权限不会出现在读模型中.
 *
 * @author XiaoYu
 * @since 2026/12/2 22:57
 */
public class AuthorizationAppService {

	private final ResourceRepository resourceRepository;
	private final PermissionRepository permissionRepository;

	public AuthorizationAppService(ResourceRepository resourceRepository,
								   PermissionRepository permissionRepository) {
		this.resourceRepository = resourceRepository;
		this.permissionRepository = permissionRepository;
	}

	/**
	 * 查询所有受权限保护的接口定义.
	 *
	 * @return 接口权限定义集合, 没有可用权限时返回空集合
	 */
	@Transactional(readOnly = true)
	public List<ApiPermissionDTO> listApiPermissions() {
		List<Resource> resources = resourceRepository.findAll();
		List<BackendResource> apiResources = resources.stream()
				.filter(Resource::isBackendMenu)
				.map(BackendResource::toBackendResource)
				.filter(resource -> resource.getBackendUri() != null && resource.getPermissionId() != null)
				.toList();

		if (apiResources.isEmpty()) {
			return List.of();
		}

		Set<PermissionId> permissionIds = apiResources.stream()
				.map(BackendResource::getPermissionId)
				.collect(Collectors.toSet());

		Map<PermissionId, Permission> enabledPermissions = permissionRepository.findByIds(permissionIds)
				.stream()
				.filter(Permission::isEnabled)
				.collect(Collectors.toMap(Permission::getId, permission -> permission));

		return apiResources.stream()
				.filter(resource -> enabledPermissions.containsKey(resource.getPermissionId()))
				.map(resource -> new ApiPermissionDTO(
						resource.getBackendUri().uri().getPath(),
						resource.getBackendUri().method(),
						enabledPermissions.get(resource.getPermissionId()).getEntity().entity()))
				.toList();
	}
}
