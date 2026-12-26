package com.xsdq.polaris.application.audit;

import java.time.LocalDateTime;

public record AuditLog(long id, LocalDateTime createTime, String requestId, String account, String nickname,
                       String eventType, String operationName, String reqMethod, String ipAddr, String country,
                       String province, String city, String result) {
  public record Detail(long id, LocalDateTime createTime, String requestId, String account, String nickname,
                       String eventType, String operationName, String reqMethod, String ipAddr, String country,
                       String province, String city, String result, String eventId, Long userId, Long operatorId,
                       String failureReason, String userAgent, String deviceType, String os, String osVersion,
                       String platform, String browser, String browserVersion, String engine, String engineVersion,
                       String district, String isp, Long targetId, String url, String permissionCode,
                       String parameter, String response, String changes, String sessionState) {}
}
