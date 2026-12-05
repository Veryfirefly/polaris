package com.xsdq.polaris.common.errors;

/**
 * 业务状态码: 与 HTTP 状态码严格分离, 按领域分段编号.
 *
 * <ul>
 *   <li>0: 成功</li>
 *   <li>10000-19999: 用户域</li>
 *   <li>20000-29999: 角色与权限域</li>
 *   <li>40000-49999: 请求/认证/授权通用</li>
 *   <li>50000-59999: 系统级异常</li>
 * </ul>
 *
 * @author XiaoYu
 * @since 2026/8/11 15:16
 */
public enum BizCode {
	SUCCESS(0, "成功"),
	USER_NOT_FOUND(10001, "用户不存在"),
	USER_FROZEN(10002, "用户已冻结"),
	ACCOUNT_EXISTS(10003, "账号已存在"),
	ROLE_NOT_FOUND(20001, "角色不存在"),
	ROLE_ENTITY_EXISTS(20002, "角色标识已存在"),
	BAD_REQUEST(40001, "错误的客户端请求"),
	UNAUTHORIZED(40002, "登录凭证已过期, 请重新登录"),
	ACCESS_DENIED(40003, "您无权访问该资源"),
	NOT_FOUND(40004, "请求的资源不存在"),
	BAD_CREDENTIALS(40005, "用户名或密码错误"),
	SYSTEM_ERROR(50001, "系统异常");

	private final int value;
	private final String description;

	BizCode(int value, String description) {
		this.value = value;
		this.description = description;
	}

	public int getValue() {
		return value;
	}

	public String getDescription() {
		return description;
	}
}
