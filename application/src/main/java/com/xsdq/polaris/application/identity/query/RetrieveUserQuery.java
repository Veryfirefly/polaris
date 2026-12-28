package com.xsdq.polaris.application.identity.query;

/**
 * 用户列表查询条件.
 *
 * @param page 页码(从1开始)
 * @param size 每页数量
 * @param keyword 账号/昵称关键字
 * @param status 用户状态, 为空表示全部
 * @author XiaoYu
 * @since 2026/12/5 22:14
 */
public record RetrieveUserQuery(int page, int size, String keyword, Short status) {

	public RetrieveUserQuery {
		if (page < 1) {
			page = 1;
		}
		if (size < 1) {
			size = 10;
		}
	}
}
