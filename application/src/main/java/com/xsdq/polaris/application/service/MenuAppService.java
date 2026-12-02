package com.xsdq.polaris.application.service;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.application.dto.MenuRouterDTO;
import com.xsdq.polaris.domain.model.resource.FrontendResource;
import com.xsdq.polaris.domain.model.resource.Resource;
import com.xsdq.polaris.domain.model.resource.ResourceId;
import com.xsdq.polaris.domain.model.role.Role;
import com.xsdq.polaris.domain.model.role.RoleId;
import com.xsdq.polaris.domain.repository.ResourceRepository;
import com.xsdq.polaris.domain.repository.RoleRepository;

import org.springframework.transaction.annotation.Transactional;

/**
 * 菜单读模型的应用服务: 按当前用户的角色查询可见的前端菜单.
 *
 * <p>本版本不做多租户, 菜单仅按角色授权过滤; 前端在页面刷新时重新拉取.
 *
 * @author XiaoYu
 * @since 2026/12/2 22:58
 */
public class MenuAppService {

	private final RoleRepository roleRepository;
	private final ResourceRepository resourceRepository;

	public MenuAppService(RoleRepository roleRepository, ResourceRepository resourceRepository) {
		this.roleRepository = roleRepository;
		this.resourceRepository = resourceRepository;
	}

	/**
	 * 查询给定角色集合下可见的前端菜单.
	 *
	 * @param roleIds 当前用户的角色ID集合.
	 * @return 前端菜单集合(扁平结构, 由前端按parentId组装菜单树)
	 */
	@Transactional(readOnly = true)
	public List<MenuRouterDTO> listEffectiveFrontendMenus(Set<RoleId> roleIds) {
		Set<ResourceId> menuIds = roleRepository.findByIds(roleIds)
				.stream()
				.filter(Role::isEnable)
				.flatMap(role -> role.getMenuIds().stream())
				.collect(Collectors.toSet());

		if (menuIds.isEmpty()) {
			return List.of();
		}

		return resourceRepository.findAllByIds(menuIds)
				.stream()
				.filter(Resource::isFrontendMenu)
				.map(FrontendResource::toFrontendResource)
				.sorted(Comparator.comparingInt(FrontendResource::getSort))
				.map(MenuRouterDTO::from)
				.toList();
	}
}
