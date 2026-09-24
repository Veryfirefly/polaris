package com.xsdq.polaris.application.exception;

import com.xsdq.polaris.common.errors.PolarisRuntimeException;

/**
 *
 * @author XiaoYu
 * @since 2026/9/18 15:04
 */
public class BizException extends PolarisRuntimeException {

	public BizException() {
	}

	public BizException(String message) {
		super(message);
	}

	public BizException(String message, Throwable cause) {
		super(message, cause);
	}

	public BizException(Throwable cause) {
		super(cause);
	}
}
