package com.xsdq.polaris.infrastructure.web;

import java.io.IOException;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xsdq.polaris.common.response.Response;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 安全处理器等非Controller场景下, 直接向响应写入统一的JSON结构.
 *
 * <p>HTTP 状态码由调用方显式传入, 与信封中的业务状态码严格分离.
 *
 * @author XiaoYu
 * @since 2026/12/2 23:10
 */
public final class HttpResponseWriter {

	private HttpResponseWriter() {
		throw new IllegalStateException("Utility classes are not allowed to be initialized.");
	}

	public static void write(HttpServletResponse response, int httpStatus, Response<?> body,
			ObjectMapper objectMapper) throws IOException {
		response.setStatus(httpStatus);
		response.setCharacterEncoding("UTF-8");
		response.setContentType("application/json");
		objectMapper.writeValue(response.getWriter(), body);
	}
}
