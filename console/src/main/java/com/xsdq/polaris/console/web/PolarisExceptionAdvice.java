package com.xsdq.polaris.console.web;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.infrastructure.security.AuthenticationFailures;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常处理: 由异常类型决定 HTTP 状态码, 响应信封只承载业务码.
 *
 * @author XiaoYu
 * @since 2026/12/2 23:24
 */
@RestControllerAdvice
public class PolarisExceptionAdvice {

  private static final Logger log = LoggerFactory.getLogger(PolarisExceptionAdvice.class);

  @ExceptionHandler(NoResourceFoundException.class)
  public ResponseEntity<Response<String>> notFoundResourceException(NoResourceFoundException exception) {
    log.info(
        "No resource found, '{} {}'",
        exception.getHttpMethod().name(),
        exception.getResourcePath());
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(Response.error(BizCode.NOT_FOUND, exception.getMessage()));
  }

  @ExceptionHandler(AuthenticationException.class)
  public ResponseEntity<Response<String>> authenticationException(AuthenticationException exception) {
    AuthenticationFailures.Failure failure = AuthenticationFailures.toFailure(exception);
    log.info("event=authentication_failed status={} code={} message={}",
        failure.httpStatus(), failure.body().getCode(), failure.body().getMessage());
    return ResponseEntity.status(failure.httpStatus()).body(failure.body());
  }

  @ExceptionHandler(BizException.class)
  public ResponseEntity<Response<Void>> bizException(BizException exception) {
    BizCode bizCode = exception.getBizCode();
    AuditFacts.failure(bizCode == BizCode.UNAUTHORIZED ? "SESSION_CONFLICT" : "BUSINESS_FAILURE");
    log.info("Business exception: [{}] {}", bizCode.getValue(), exception.getMessage());
    return ResponseEntity.status(toHttpStatus(bizCode))
        .body(Response.error(bizCode, exception.getMessage()));
  }

  private static HttpStatus toHttpStatus(BizCode bizCode) {
    return switch (bizCode) {
      case USER_NOT_FOUND, ROLE_NOT_FOUND, NOT_FOUND -> HttpStatus.NOT_FOUND;
      case UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
      case ACCESS_DENIED -> HttpStatus.FORBIDDEN;
      case SYSTEM_ERROR -> HttpStatus.INTERNAL_SERVER_ERROR;
      default -> HttpStatus.BAD_REQUEST;
    };
  }

  @ExceptionHandler(org.springframework.dao.DuplicateKeyException.class)
  public ResponseEntity<Response<Void>> duplicateKey() {
    AuditFacts.failure("BUSINESS_FAILURE");
    return ResponseEntity.badRequest().body(Response.error(BizCode.BAD_REQUEST, "有效记录中已存在相同标识或路径"));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<Response<Void>> illegalArgumentException(IllegalArgumentException exception) {
    log.info("Illegal argument: {}", exception.getMessage());
    return ResponseEntity.badRequest().body(Response.error(BizCode.BAD_REQUEST, exception.getMessage()));
  }

  @ExceptionHandler({org.springframework.http.converter.HttpMessageNotReadableException.class,
      org.springframework.web.bind.ServletRequestBindingException.class,
      org.springframework.beans.TypeMismatchException.class, org.springframework.validation.BindException.class})
  public ResponseEntity<Response<Void>> invalidRequest() {
    return ResponseEntity.badRequest().body(Response.error(BizCode.BAD_REQUEST, "请求参数不合法"));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Response<Void>> unexpectedException(Exception exception) {
    log.error("Unexpected exception occurred.", exception);
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Response.error(BizCode.SYSTEM_ERROR));
  }
}
