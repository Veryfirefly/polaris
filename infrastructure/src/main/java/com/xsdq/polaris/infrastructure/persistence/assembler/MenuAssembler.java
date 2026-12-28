package com.xsdq.polaris.infrastructure.persistence.assembler;

import com.xsdq.polaris.domain.identity.model.resource.Resource;
import com.xsdq.polaris.domain.identity.model.resource.BackendResource;
import com.xsdq.polaris.domain.identity.model.resource.BackendURI;
import com.xsdq.polaris.domain.identity.model.resource.FrontendResource;
import com.xsdq.polaris.domain.identity.model.resource.FrontendURI;
import com.xsdq.polaris.domain.identity.model.resource.ResourceId;
import com.xsdq.polaris.domain.identity.model.resource.ResourceName;
import com.xsdq.polaris.domain.identity.model.resource.ResourceType;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.infrastructure.persistence.MenuPO;

/**
 *
 * @author XiaoYu
 * @since 2026/9/8 11:25
 */
public class MenuAssembler {

	public static Resource toDomain(MenuPO menuPO) {
		ResourceType type = ResourceType.of(menuPO.getType());

		Resource resource = switch (type) {
			case API -> BackendResource.reconstitute(
					ResourceId.of(menuPO.getId()),
					ResourceId.of(menuPO.getParentId()),
					menuPO.getCreateTime(),
					menuPO.getUpdateTime(),
					BackendURI.of(menuPO.getUrl(), menuPO.getMethod()),
					PermissionId.of(menuPO.getPermissionId()),
					menuPO.getRemark(),
					menuPO.getTitle(),
					ResourceName.of(menuPO.getName()),
					menuPO.getSort() == null ? 0 : menuPO.getSort()
			);
			case DIRECTORY, MENU -> FrontendResource.reconstitute(
					ResourceId.of(menuPO.getId()),
					ResourceId.of(menuPO.getParentId()),
					type,
					menuPO.getCreateTime(),
					menuPO.getUpdateTime(),
					ResourceName.of(menuPO.getName()),
					menuPO.getComponent(),
					menuPO.getRedirect(),
					FrontendURI.create(menuPO.getPath()),
					menuPO.getSort() == null ? 0 : menuPO.getSort(),
					menuPO.getIconPath(),
					Boolean.TRUE.equals(menuPO.getCacheable()),
					Boolean.TRUE.equals(menuPO.getHidden()),
					Boolean.TRUE.equals(menuPO.getHiddenHeader()),
					Boolean.TRUE.equals(menuPO.getHiddenChildrenInMenu()),
					menuPO.getTarget(),
					menuPO.getRemark(),
					menuPO.getTitle(),
					menuPO.getPermissionId() == null ? null : PermissionId.of(menuPO.getPermissionId())
			);
		};
		return Resource.restoreProtection(resource, Boolean.TRUE.equals(menuPO.getBuiltin()));
	}

	public static MenuPO toPO(Resource menu) {
		return switch (menu.getType()) {
			case API -> convertFromBackendMenu((BackendResource) menu);
			case DIRECTORY, MENU -> convertFromFrontendMenu((FrontendResource) menu);
		};
	}

	private static MenuPO convertFromBackendMenu(BackendResource menu) {
		BackendURI backendUri = menu.getBackendUri();
		MenuPO menuPO = new MenuPO();
		if (menu.getId().value() > 0) menuPO.setId(menu.getId().value());
		menuPO.setParentId(menu.getParentId().value());
		menuPO.setType(menu.getType().value());
		menuPO.setUrl(backendUri.path());
		menuPO.setName(menu.getName().name());
		menuPO.setSort(menu.getSort());
		menuPO.setMethod(backendUri.method());
		menuPO.setPermissionId(menu.getPermissionId().value());
		menuPO.setRemark(menu.getRemark());
		menuPO.setTitle(menu.getTitle());
		menuPO.setCreateTime(menu.getCreateTime());
		menuPO.setUpdateTime(menu.getUpdateTime());
		return menuPO;
	}

	private static MenuPO convertFromFrontendMenu(FrontendResource menu) {
		MenuPO menuPO = new MenuPO();
		if (menu.getId().value() > 0) menuPO.setId(menu.getId().value());
		menuPO.setParentId(menu.getParentId().value());
		menuPO.setType(menu.getType().value());
		menuPO.setName(menu.getName().name());
		menuPO.setComponent(menu.getComponent());
		menuPO.setRedirect(menu.getRedirect());
		menuPO.setPath(menu.getFrontendUri().uri().toString());
		if (menu.getPermissionId() != null) menuPO.setPermissionId(menu.getPermissionId().value());
		menuPO.setSort(menu.getSort());
		menuPO.setIconPath(menu.getIcon());
		menuPO.setCacheable(menu.isCacheable());
		menuPO.setHidden(menu.isHidden());
		menuPO.setHiddenHeader(menu.isHiddenHeader());
		menuPO.setHiddenChildrenInMenu(menu.isHiddenChildrenInMenu());
		menuPO.setTarget(menu.getTarget());
		menuPO.setRemark(menu.getRemark());
		menuPO.setTitle(menu.getTitle());
		menuPO.setCreateTime(menu.getCreateTime());
		menuPO.setUpdateTime(menu.getUpdateTime());
		return menuPO;
	}
}
