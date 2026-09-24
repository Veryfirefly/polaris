package com.xsdq.polaris.infrastructure.persistence.assembler;

import com.xsdq.polaris.domain.model.menu.AbstractMenu;
import com.xsdq.polaris.domain.model.menu.BackendMenu;
import com.xsdq.polaris.domain.model.menu.BackendURI;
import com.xsdq.polaris.domain.model.menu.FrontendMenu;
import com.xsdq.polaris.domain.model.menu.FrontendURI;
import com.xsdq.polaris.domain.model.menu.MenuId;
import com.xsdq.polaris.domain.model.menu.MenuName;
import com.xsdq.polaris.domain.model.menu.MenuType;
import com.xsdq.polaris.domain.model.role.PermissionId;
import com.xsdq.polaris.infrastructure.persistence.MenuPO;

/**
 *
 * @author XiaoYu
 * @since 2026/9/8 11:25
 */
public class MenuAssembler {

	public static AbstractMenu toDomain(MenuPO menuPO) {
		MenuType type = MenuType.of(menuPO.getType());

		return switch (type) {
			case API -> BackendMenu.reconstitute(
					MenuId.of(menuPO.getId()),
					MenuId.of(menuPO.getParentId()),
					type,
					menuPO.getCreateTime(),
					menuPO.getUpdateTime(),
					BackendURI.of(menuPO.getUrl(), menuPO.getMethod()),
					PermissionId.of(menuPO.getPermissionId()),
					menuPO.getRemark(),
					menuPO.getTitle()
			);
			case DIRECTORY, MENU -> FrontendMenu.reconstitute(
					MenuId.of(menuPO.getId()),
					MenuId.of(menuPO.getParentId()),
					type,
					menuPO.getCreateTime(),
					menuPO.getUpdateTime(),
					MenuName.of(menuPO.getName()),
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

	public static MenuPO toPO(AbstractMenu menu) {
		return switch (menu.getType()) {
			case API -> convertFromBackendMenu((BackendMenu) menu);
			case DIRECTORY, MENU -> convertFromFrontendMenu((FrontendMenu) menu);
		};
	}

	private static MenuPO convertFromBackendMenu(BackendMenu menu) {
		BackendURI backendUri = menu.getBackendUri();
		MenuPO menuPO = new MenuPO();
		menuPO.setId(menu.getId().value());
		menuPO.setParentId(menu.getParentId().value());
		menuPO.setType(menu.getType().type());
		menuPO.setUrl(backendUri.uri().toString());
		menuPO.setMethod(backendUri.method());
		menuPO.setPermissionId(menu.getPermissionId().value());
		menuPO.setRemark(menu.getRemark());
		menuPO.setTitle(menu.getTitle());
		menuPO.setCreateTime(menu.getCreateTime());
		menuPO.setUpdateTime(menu.getUpdateTime());
		return menuPO;
	}

	private static MenuPO convertFromFrontendMenu(FrontendMenu menu) {
		MenuPO menuPO = new MenuPO();
		menuPO.setId(menu.getId().value());
		menuPO.setParentId(menu.getParentId().value());
		menuPO.setType(menu.getType().type());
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
