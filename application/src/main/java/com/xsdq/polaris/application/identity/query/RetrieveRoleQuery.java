package com.xsdq.polaris.application.identity.query;

/**
 * 角色列表查询条件.
 *
 * @param page 页码(从1开始)
 * @param size 每页数量
 * @param keyword 角色名称/标识关键字
 * @author XiaoYu
 * @since 2026/12/5 22:15
 */
public record RetrieveRoleQuery(int page, int size, String keyword) {

	public RetrieveRoleQuery {
		if (page < 1) {
			page = 1;
		}
		if (size < 1) {
			size = 10;
		}
	}
}
