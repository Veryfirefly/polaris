package com.xsdq.polaris.application.identity.dto.menu;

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
		String target) {}
