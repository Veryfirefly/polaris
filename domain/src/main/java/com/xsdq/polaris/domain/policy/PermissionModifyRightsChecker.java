package com.xsdq.polaris.domain.policy;

import com.xsdq.polaris.domain.model.user.UserId;

/**
 *
 * @author XiaoYu
 * @since 2026/9/3 11:37
 */
public interface PermissionModifyRightsChecker {

	/**
	 * TODO 接口未设计完成, 用户未区分管理员状态
	 */
	boolean hasModifyRights(UserId userId);
}
