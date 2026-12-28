package com.xsdq.polaris.console.audit;

import static com.xsdq.polaris.console.audit.AuditParameters.clean;

import com.xsdq.polaris.application.audit.capture.AuditFacts;
import com.xsdq.polaris.application.audit.event.AuditEvent;
import com.xsdq.polaris.application.audit.port.AuditPublisher;
import com.xsdq.polaris.application.identity.dto.permission.ApiPermissionDTO;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.web.LoginRequest;
import com.xsdq.polaris.infrastructure.security.PolarisUserDetails;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;
import org.slf4j.*;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class AuditFilter extends OncePerRequestFilter {
  private static final Logger LOG = LoggerFactory.getLogger(AuditFilter.class);
  private final AuditPublisher publisher;
  private final ClientAddress address;
  private final AuditParameters parameters;

  public AuditFilter(AuditPublisher publisher, ClientAddress address, AuditParameters parameters) {
    this.publisher = publisher;
    this.address = address;
    this.parameters = parameters;
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws IOException, ServletException {
    String requestId = UUID.randomUUID().toString();
    response.setHeader("X-Request-Id", requestId);
    try (var ignored = MDC.putCloseable("requestId", requestId); var facts = AuditFacts.open()) {
      boolean completed = false;
      try {
        chain.doFilter(request, response);
        completed = true;
      } finally {
        try {
          record(request, completed ? response.getStatus() : 500, requestId, facts);
        } catch (RuntimeException failure) {
          LOG.error("event=audit_capture_failed requestId={} error={}", requestId, failure.getClass().getSimpleName());
        }
      }
    }
  }

  private void record(HttpServletRequest request, int status, String requestId, AuditFacts facts) {
    var actor = (PolarisUserDetails) request.getAttribute(PolarisUserDetails.class.getName());
    var rule = (ApiPermissionDTO) request.getAttribute(ApiPermissionDTO.class.getName());
    var handler = request.getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE);
    var policy = handler instanceof HandlerMethod method ? method.getMethodAnnotation(AuditOperation.class) : null;
    boolean login = "/api/auth/login".equals(request.getRequestURI().substring(request.getContextPath().length()))
        && "POST".equals(request.getMethod());
    boolean denied = actor != null && status == 403;
    if (!login && policy == null && !denied && facts.sessions().isEmpty()) return;

    String ip = clean(address.resolve(request), 64);
    String agent = clean(request.getHeader("User-Agent"), 512);
    var source = new AuditEvent.Request(requestId, ip, agent);
    Long operator = actor == null ? null : Long.valueOf(actor.getId());
    for (var event : facts.sessions()) {
      Long initiatedBy = "FORCED_LOGOUT".equals(event.type()) ? operator : Long.valueOf(event.userId());
      publisher.publish(AuditEvent.login(source, initiatedBy, event.userId(), account(event.account()), event.type(), null));
    }
    if (login) {
      if (facts.sessions().isEmpty()) {
        String reason = facts.reason();
        if (reason == null) reason = status >= 500 ? "SYSTEM_ERROR" : status == 400 ? "INVALID_REQUEST"
            : facts.loginId() == null ? "ACCOUNT_NOT_FOUND" : "INVALID_PASSWORD";
        String input = (String) request.getAttribute(LoginRequest.class.getName());
        publisher.publish(AuditEvent.login(source, facts.loginId(), facts.loginId(), account(input), "LOGIN_FAILURE", reason));
      }
      return;
    }
    if (policy == null && !denied) return;
    String result = outcome(status, facts.reason());
    Object code = request.getAttribute(Response.class.getName());
    String summary = "HTTP " + status + (code == null ? "" : " · 业务码 " + code);
    String title = rule != null && rule.title() != null ? rule.title() : "未匹配接口";
    var initiatedBy = new AuditEvent.Operator(operator, actor == null ? "" : clean(actor.getAccount(), 128),
        actor == null ? null : clean(actor.getNickname(), 64));
    publisher.publish(AuditEvent.operation(source, initiatedBy, result, facts.targetId(),
        title, rule == null ? null : rule.permissionCode(), clean(request.getMethod(), 32),
        clean(request.getRequestURI(), 512), parameters.request(request, policy), summary,
        parameters.changes(facts.changes(), policy), facts.sessionState()));
  }

  private static String outcome(int status, String reason) {
    if (status == 403) return "ACCESS_DENIED";
    if (status >= 500) return "SYSTEM_ERROR";
    if (status < 400) return "SUCCESS";
    return "BUSINESS_FAILURE".equals(reason) ? "BUSINESS_FAILURE" : "VALIDATION_FAILURE";
  }

  private static String account(String value) {
    return value == null ? "" : clean(value, 128);
  }
}
