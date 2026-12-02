package com.xsdq.polaris.common.errors;

/**
 *
 * @author XiaoYu
 * @since 2026/9/18 15:04
 */
public class BizException extends PolarisRuntimeException {

	private final BizCode bizCode;

	public BizException(BizCode bizCode) {
		super(bizCode.getDescription());
		this.bizCode = bizCode;
	}

	public BizException(BizCode bizCode, String message) {
		super(message);
		this.bizCode = bizCode;
	}

	public BizException(BizCode bizCode, String message, Throwable cause) {
		super(message, cause);
		this.bizCode = bizCode;
	}

	public BizException(BizCode bizCode, Throwable cause) {
		super(cause);
		this.bizCode = bizCode;
	}

	public BizCode getBizCode() {
		return bizCode;
	}

	public int getBizCodeValue() {
		return bizCode.getValue();
	}
}
