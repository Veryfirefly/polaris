package com.xsdq.polaris.common.response;

import com.xsdq.polaris.common.errors.BizCode;

/**
 * RESTful 响应信封: {@code code} 为业务状态码(见 {@link BizCode}), 与 HTTP 状态码严格分离.
 *
 * <p>HTTP 状态码表达传输/协议语义(401/403/404/400/500), 由控制器或异常处理器设置;
 * 信封中的 {@code code} 只表达业务结果, 成功为 {@link BizCode#SUCCESS} 的值(0).
 *
 * @author XiaoYu
 * @since 2026/8/11 15:16
 */
public class Response<T> {

  private final int code;
  private final String message;
  private final T data;

  protected Response(int code, String message, T data) {
    this.code = code;
    this.message = message;
    this.data = data;
  }

  public static <T> Response<T> ok(T data) {
    return new Response<>(BizCode.SUCCESS.getValue(), BizCode.SUCCESS.getDescription(), data);
  }

  public static <T> Response<T> ok() {
    return ok(null);
  }

  public static <T> Response<T> error(BizCode bizCode) {
    return new Response<>(bizCode.getValue(), bizCode.getDescription(), null);
  }

  public static <T> Response<T> error(BizCode bizCode, String message) {
    return new Response<>(bizCode.getValue(), message, null);
  }

  public static <T> Response<T> error(int code, String message) {
    return new Response<>(code, message, null);
  }

  public int getCode() {
    return code;
  }

  public String getMessage() {
    return message;
  }

  public T getData() {
    return data;
  }
}
