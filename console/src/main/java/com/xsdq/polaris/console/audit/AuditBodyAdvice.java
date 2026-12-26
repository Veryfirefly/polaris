package com.xsdq.polaris.console.audit;

import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.web.LoginRequest;
import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Type;
import org.springframework.core.MethodParameter;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.*;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.*;

/** 复用 MVC 已转换的请求值，响应只取业务码，不复制请求流或缓存响应正文。 */
@ControllerAdvice
public class AuditBodyAdvice extends RequestBodyAdviceAdapter implements ResponseBodyAdvice<Object> {
  private final HttpServletRequest request;

  public AuditBodyAdvice(HttpServletRequest request) { this.request = request; }

  @Override
  public boolean supports(MethodParameter method, Type type, Class<? extends HttpMessageConverter<?>> converter) {
    return method.hasMethodAnnotation(AuditOperation.class) || type == LoginRequest.class;
  }

  @Override
  public Object afterBodyRead(Object body, HttpInputMessage message, MethodParameter method,
                              Type type, Class<? extends HttpMessageConverter<?>> converter) {
    if (body instanceof LoginRequest login) request.setAttribute(LoginRequest.class.getName(), login.account());
    else request.setAttribute(AuditOperation.class.getName(), body);
    return body;
  }

  @Override
  public boolean supports(MethodParameter method, Class<? extends HttpMessageConverter<?>> converter) {
    return true;
  }

  @Override
  public Object beforeBodyWrite(Object body, MethodParameter method, MediaType type,
                                Class<? extends HttpMessageConverter<?>> converter,
                                ServerHttpRequest input, ServerHttpResponse output) {
    if (body instanceof Response<?> response) request.setAttribute(Response.class.getName(), response.getCode());
    return body;
  }
}
