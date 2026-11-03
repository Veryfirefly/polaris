package com.xsdq.polaris.common.errors;

/**
 *
 * @author XiaoYu
 * @since 2026/10/27 20:29
 */
public class UserNotFoundException extends PolarisRuntimeException {

	public UserNotFoundException() {
	}

	public UserNotFoundException(String message) {
		super(message);
	}

	public UserNotFoundException(String message, Throwable cause) {
		super(message, cause);
	}

	public UserNotFoundException(Throwable cause) {
		super(cause);
	}
}
