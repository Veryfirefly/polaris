package com.xsdq.polaris.infrastructure.persistence.assembler;

import com.xsdq.polaris.domain.model.resource.Resource;
import com.xsdq.polaris.domain.model.resource.BackendResource;
import com.xsdq.polaris.domain.model.resource.BackendURI;
import com.xsdq.polaris.domain.model.resource.FrontendResource;
import com.xsdq.polaris.domain.model.resource.FrontendURI;
import com.xsdq.polaris.domain.model.resource.ResourceId;
import com.xsdq.polaris.domain.model.resource.ResourceName;
import com.xsdq.polaris.domain.model.resource.ResourceType;
import com.xsdq.polaris.domain.model.role.PermissionId;
import com.xsdq.polaris.infrastructure.persistence.MenuPO;

/**
 *
 * @author XiaoYu
 * @since 2026/9/8 11:25
 */
public class MenuAssembler {

	public static Resource toDomain(MenuPO menuPO) {
		ResourceType type = ResourceType.of(menuPO.getType());

		return switch (type) {
			case API -> BackendResource.reconstitute(
					ResourceId.of(menuPO.getId()),
					ResourceId.of(menuPO.getParentId()),
					type,
					menuPO.getCreateTime(),
					menuPO.getUpdateTime(),
					BackendURI.of(menuPO.getUrl(), menuPO.getMethod()),
					PermissionId.of(menuPO.getPermissionId()),
					menuPO.getRemark(),
					menuPO.getTitle()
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
					FrontendURI.create(menuPO.getRedirect()),
					menuPO.getSort(),
					menuPO.getIconPath(),
					menuPO.getCacheable(),
					menuPO.getHidden(),
					menuPO.getHiddenHeader(),
					menuPO.getHiddenChildrenInMenu(),
					menuPO.getTarget(),
					menuPO.getRemark(),
					menuPO.getTitle()
			);
		};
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
		menuPO.setId(menu.getId().value());
		menuPO.setParentId(menu.getParentId().value());
		menuPO.setType(menu.getType().value());
		menuPO.setUrl(backendUri.uri().toString());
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
		menuPO.setId(menu.getId().value());
		menuPO.setParentId(menu.getParentId().value());
		menuPO.setType(menu.getType().value());
		menuPO.setName(menu.getName().name());
		menuPO.setComponent(menu.getComponent());
		menuPO.setRedirect(menu.getRedirect());
		menuPO.setPath(menu.getFrontendUri().uri().toString());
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
