package com.xsdq.polaris.common.errors;

public enum BizCode {
	SUCCESS(0, "成功"),
	USER_NOT_FOUND(1001, "用户不存在"),
	USER_FROZEN(1002, "用户已冻结"),
	BAD_REQUEST(400, "错误的客户端请求"),
	FORBIDDEN(401, "用户已被禁止访问");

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
