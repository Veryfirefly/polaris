package com.xsdq.polaris.application.identity.query;

import java.util.Set;

/**
 *
 * @author XiaoYu
 * @since 2026/10/29 16:12
 */
public record RetrievePermissionQuery(Set<Long> roleIds) {

	public RetrievePermissionQuery {
		if (roleIds == null) {
			throw new IllegalArgumentException("roleIds cannot be null");
		}
	}

	public static RetrievePermissionQuery create(Set<Long> roleIds) {
		return new RetrievePermissionQuery(roleIds);
	}
}
