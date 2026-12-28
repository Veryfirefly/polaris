package com.xsdq.polaris.application.identity.service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.application.identity.dto.permission.ApiPermissionDTO;
import com.xsdq.polaris.domain.identity.model.resource.BackendResource;
import com.xsdq.polaris.domain.identity.model.resource.Resource;
import com.xsdq.polaris.domain.identity.model.permission.Permission;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.repository.PermissionRepository;
import com.xsdq.polaris.domain.identity.repository.ResourceRepository;

import com.xsdq.polaris.application.transaction.ReadTransaction;

/**
 * 授权决策的应用服务: 提供"接口路径 + 请求方法 -> 所需权限码"的只读读模型.
 *
 * <p>接口与权限的关联来自菜单资源(API类型菜单的url/method与permission_id),
 * 禁用或缺失的权限保留路径并拒绝访问，避免回退到更宽泛的规则。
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
	@ReadTransaction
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
				.map(resource -> new ApiPermissionDTO(
						resource.getBackendUri().path(),
						resource.getBackendUri().method(),
						enabledPermissions.containsKey(resource.getPermissionId())
								? enabledPermissions.get(resource.getPermissionId()).getEntity().entity() : null, resource.getTitle()))
				.toList();
	}
}
