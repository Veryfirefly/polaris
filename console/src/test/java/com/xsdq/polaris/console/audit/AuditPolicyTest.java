package com.xsdq.polaris.console.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xsdq.polaris.application.audit.capture.AuditFacts;
import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Proxy;
import java.util.*;
import org.junit.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import static org.junit.Assert.*;

public class AuditPolicyTest {
  @Test
  public void controllerWritesHaveExactlyOneAuditDecision() throws Exception {
    var scanner = new ClassPathScanningCandidateComponentProvider(false);
    scanner.addIncludeFilter(new AnnotationTypeFilter(Controller.class));
    int checked = 0;
    for (var controller : scanner.findCandidateComponents("com.xsdq.polaris")) {
      var type = Class.forName(controller.getBeanClassName());
      for (var method : type.getMethods()) {
        var mapping = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
        if (mapping == null) continue;
        var operation = method.getAnnotation(AuditOperation.class);
        var ignore = method.getAnnotation(AuditIgnore.class);
        if (ignore != null) assertFalse(method.toString(), ignore.value().isBlank());
        assertFalse(method.toString(), operation != null && ignore != null);
        var methods = Arrays.asList(mapping.method());
        if (!methods.isEmpty() && methods.stream().allMatch(
            m -> Set.of(RequestMethod.GET, RequestMethod.OPTIONS, RequestMethod.HEAD).contains(m))) continue;
        assertTrue(method.toString(), operation != null || ignore != null);
        checked++;
      }
    }
    assertTrue("未扫描到业务写入口", checked >= 15);
  }

  @AuditOperation(ignore = "comment", mask = "name", keep = {"email", "password"})
  public void policy() {}

  @Test
  public void deepMaskingNeverKeepsCredentialsAndLimitsSize() throws Exception {
    var policy = getClass().getMethod("policy").getAnnotation(AuditOperation.class);
    var json = new ObjectMapper();
    var masker = new AuditParameters(json);
    var request = request("127.0.0.1", "", Map.of("name", "secret-name", "email", "allowed",
        "comment", "ignore-me", "fields", List.of(Map.of("api_key", "bad", "accessToken", "bad",
        "password", "bad", "contact", "13812345678", "text", "x".repeat(300)))));
    var body = json.readTree(masker.request(request, policy)).path("body");
    assertEquals("***", body.path("name").asText());
    assertEquals("allowed", body.path("email").asText());
    assertFalse(body.has("comment"));
    assertFalse(body.toString().contains("bad"));
    assertFalse(body.toString().contains("13812345678"));
    assertEquals(256, body.at("/fields/0/text").asText().length());
  }

  @Test
  public void trustOnlyConfiguredProxiesAndLiteralIpAddresses() {
    var resolver = new ClientAddress("10.0.0.0/8,2001:db8:ff::/48");
    assertEquals("192.0.2.4", resolver.resolve(request("192.0.2.4", "10.1.2.3", null)));
    assertEquals("192.0.2.4", resolver.resolve(request("10.1.0.1", "1.2.3.4,192.0.2.4,10.0.1.2", null)));
    assertEquals("10.1.0.1", resolver.resolve(request("10.1.0.1", "192.0.2.4,example.org", null)));
    assertEquals("2001:db8:0:0:0:0:0:1",
        resolver.resolve(request("2001:db8:ff::1", "2001:db8::1,10.0.0.2", null)));
  }

  @Test
  public void rolledBackAttemptsCannotPublishSessionEventsOrDifferences() {
    try (var facts = AuditFacts.open()) {
      for (boolean commit : new boolean[]{false, true}) {
        TransactionSynchronizationManager.initSynchronization();
        try {
          AuditFacts.change(1L, Map.of("unchanged", 1), Map.of("unchanged", 1, "status", "NORMAL"));
          AuditFacts.session("LOGIN_SUCCESS", 1L, "test", "ACTIVE");
          assertTrue(facts.sessions().isEmpty());
          assertTrue(facts.changes().isEmpty());
          if (commit) TransactionSynchronizationManager.getSynchronizations().forEach(sync -> sync.afterCommit());
        } finally {
          TransactionSynchronizationManager.clearSynchronization();
        }
      }
      assertEquals(1, facts.sessions().size());
      assertEquals(1, facts.changes().size());
      assertEquals("status", facts.changes().getFirst().field());
    }
  }

  private HttpServletRequest request(String remote, String chain, Object body) {
    return (HttpServletRequest) Proxy.newProxyInstance(getClass().getClassLoader(),
        new Class<?>[]{HttpServletRequest.class}, (proxy, method, args) -> switch (method.getName()) {
          case "getRemoteAddr" -> remote;
          case "getHeaders" -> Collections.enumeration(List.of(chain));
          case "getParameterMap" -> Map.of();
          case "getAttribute" -> AuditOperation.class.getName().equals(args[0]) ? body : null;
          default -> throw new UnsupportedOperationException(method.toString());
        });
  }
}
