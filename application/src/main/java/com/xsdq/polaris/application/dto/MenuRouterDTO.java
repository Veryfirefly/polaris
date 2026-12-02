package com.xsdq.polaris.application.dto;

import com.xsdq.polaris.domain.model.resource.FrontendResource;

/**
 * 前端菜单(路由)读模型: 扁平结构, 由前端按 parentId 组装菜单树.
 *
 * @author XiaoYu
 * @since 2026/12/2 22:56
 */
public record MenuRouterDTO(
		long id,
		long parentId,
		String name,
		String path,
		String component,
		String redirect,
		String icon,
		String title,
		int sort,
		boolean hidden,
		boolean cacheable,
		boolean hiddenHeader,
		boolean hiddenChildrenInMenu,
		String target) {

	public static MenuRouterDTO from(FrontendResource menu) {
		return new MenuRouterDTO(
				menu.getId().value(),
				menu.getParentId().value(),
				menu.getName().name(),
				menu.getFrontendUri().uri().toString(),
				menu.getComponent(),
				menu.getRedirect(),
				menu.getIcon(),
				menu.getTitle(),
				menu.getSort(),
				menu.isHidden(),
				menu.isCacheable(),
				menu.isHiddenHeader(),
				menu.isHiddenChildrenInMenu(),
				menu.getTarget());
	}
}
