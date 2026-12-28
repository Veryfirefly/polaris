package com.xsdq.polaris.application.audit.event;

import static org.junit.Assert.*;

import java.util.List;
import org.junit.Test;

public class AuditEventTest {
  private final AuditEvent.Request request =
      new AuditEvent.Request("request", "127.0.0.1", "agent");

  @Test
  public void sessionsKeepSeparateOperatorAndSubjectAndSupportUnknownAccounts() {
    var logout = AuditEvent.login(request, 1L, 2L, "subject", "FORCED_LOGOUT", null);
    assertEquals(Long.valueOf(1), logout.operatorId());
    assertEquals(Long.valueOf(2), logout.userId());
    assertEquals("SUCCESS", logout.result());
    assertNull(logout.operationName());
    var unknown =
        AuditEvent.login(request, null, null, "unknown", "LOGIN_FAILURE", "ACCOUNT_NOT_FOUND");
    assertNull(unknown.userId());
    assertEquals("FAILURE", unknown.result());
    assertEquals("ACCOUNT_NOT_FOUND", unknown.failureReason());
    assertEquals(logout.requestId(), unknown.requestId());
    assertNotEquals(logout.eventId(), unknown.eventId());
  }

  @Test
  public void operationsKeepTheResultAndNeverSetASessionEventType() {
    for (String result :
        List.of(
            "SUCCESS", "ACCESS_DENIED", "VALIDATION_FAILURE", "SYSTEM_ERROR", "BUSINESS_FAILURE")) {
      var event =
          AuditEvent.operation(
              request,
              new AuditEvent.Operator(2L, "test", "测试"),
              result,
              42L,
              "修改角色",
              "role:edit",
              "PUT",
              "/roles/42",
              "{}",
              "summary",
              "[]",
              "UNKNOWN");
      assertEquals(event.userId(), event.operatorId());
      assertNull(event.eventType());
      assertEquals(result, event.result());
      assertEquals("SUCCESS".equals(result) ? null : result, event.failureReason());
      assertEquals(Long.valueOf(42), event.targetId());
      assertEquals("UNKNOWN", event.sessionState());
      assertEquals("[]", event.changes());
    }
  }
}
