package com.xsdq.polaris.domain.identity.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.xsdq.polaris.domain.identity.model.resource.Resource;
import com.xsdq.polaris.domain.identity.model.resource.BackendResource;
import com.xsdq.polaris.domain.identity.model.resource.FrontendResource;
import com.xsdq.polaris.domain.identity.model.resource.ResourceId;

/**
 * 我们在领域对象创建时区分出前端{@link FrontendResource}和后端{@link BackendResource}菜单资源,
 *
 *
 * @author XiaoYu
 * @since 2026/9/2 16:41
 */
public interface ResourceRepository {

	/**
	 * 查找所有菜单项, 不区分{@link FrontendResource}和{@link BackendResource}
	 *
	 * @return 菜单集合
	 */
	<T extends Resource> List<T> findAll();

	/**
	 * 查找租户内配置的菜单项, 不区分{@link FrontendResource}和{@link BackendResource}
	 *
	 * @param <T> {@link Resource}的子类实现, 分为{@link FrontendResource},{@link BackendResource}
	 * @return 菜单集合
	 */
	<T extends Resource> List<T> findAllByIds(Collection<ResourceId> resourceIds);

	<T extends Resource> Optional<T> findById(ResourceId resourceId);

	ResourceId save(Resource menu);

	default List<BackendResource> findAllBackendResourcesByIds(Collection<ResourceId> resourceIds) {
		return findAllByIds(resourceIds)
				.stream()
				.filter(Resource::isBackendMenu)
				.map(BackendResource::toBackendResource)
				.toList();
	}

	default List<FrontendResource> findAllFrontendResourcesByIds(Collection<ResourceId> resourceIds) {
		return findAllByIds(resourceIds)
				.stream()
				.filter(Resource::isFrontendMenu)
				.map(FrontendResource::toFrontendResource)
				.toList();
	}

	void remove(Resource menu);
}
