package com.xsdq.polaris.infrastructure.security;

import com.xsdq.polaris.application.identity.dto.permission.ApiPermissionDTO;
import com.xsdq.polaris.application.identity.service.AuthorizationAppService;
import com.xsdq.polaris.domain.identity.model.resource.BackendURI;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.Test;
import org.springframework.http.server.RequestPath;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.web.util.ServletRequestPathUtils;

import java.lang.reflect.Proxy;
import java.util.List;
import static org.junit.Assert.*;

public class DatabaseAuthorizationTest {
  private boolean allowed(String verb, String uri, String authority, ApiPermissionDTO... rules) {
    var source = new AuthorizationAppService(null, null) {
      @Override public List<ApiPermissionDTO> listApiPermissions() { return List.of(rules); }
    };
    var principal = new UsernamePasswordAuthenticationToken("user", null,
        List.of(new SimpleGrantedAuthority(authority)));
    var request = (HttpServletRequest) Proxy.newProxyInstance(getClass().getClassLoader(),
        new Class<?>[]{HttpServletRequest.class}, (proxy, method, args) -> switch (method.getName()) {
          case "getMethod" -> verb;
          case "getAttribute" -> ServletRequestPathUtils.PATH_ATTRIBUTE.equals(args[0])
              ? RequestPath.parse(uri, "") : null;
          default -> null;
        });
    var manager = new DatabaseDecisionAuthorizationManager(source);
    return manager.check(() -> principal, new RequestAuthorizationContext(request)).isGranted();
  }

  @Test public void specificRulesWinRegardlessOfDatabaseOrder() {
    var broad = new ApiPermissionDTO("/api/users/**", "PUT", "update");
    var narrow = new ApiPermissionDTO("/api/users/{id}/status", "PUT", "status");
    String path = "/api/users/42/status";
    assertFalse(allowed("PUT", path, "update", broad, narrow));
    assertFalse(allowed("PUT", path, "update", narrow, broad));
    assertTrue(allowed("PUT", path, "status", broad, narrow));
    assertFalse(allowed("GET", path, "status", broad, narrow));
    assertFalse(allowed("PUT", path, "update", broad, new ApiPermissionDTO(narrow.path(), "PUT", null)));
  }

  @Test public void sharedPermissionAndExactMatch() {
    var query = new ApiPermissionDTO("/api/users", "GET", "query");
    var detail = new ApiPermissionDTO("/api/users/{id}", "GET", "query");
    var all = new ApiPermissionDTO("/api/users/all", "GET", "all");
    assertTrue(allowed("GET", "/api/users", "query", detail, query));
    assertTrue(allowed("GET", "/api/users/42", "query", detail, query));
    assertFalse(allowed("GET", "/api/users/all", "query", detail, all));
    assertFalse(allowed("GET", "/api/users/42/status", "query", detail, query));
    assertFalse(allowed("GET", "/api/users/42", "query", detail, detail));
  }

  @Test public void rejectsMalformedAndAmbiguousTemplates() {
    SpringApiPatterns policy = new SpringApiPatterns();
    var rule = BackendURI.of("/api/users/{userId}", "get");
    assertEquals("GET", rule.method());
    assertThrows(IllegalArgumentException.class,
        () -> policy.validate(BackendURI.of("/api/users/{id}", "GET"), List.of(rule)));
    assertThrows(IllegalArgumentException.class, () -> BackendURI.of("/api/**/status", "GET"));
    assertThrows(IllegalArgumentException.class, () -> BackendURI.of("/api/{id}/{id}", "GET"));
    policy.validate(BackendURI.of("/api/users/all", "GET"), List.of(rule));
    policy.validate(BackendURI.of("/api/users/{id}", "DELETE"), List.of(rule));
  }
}
