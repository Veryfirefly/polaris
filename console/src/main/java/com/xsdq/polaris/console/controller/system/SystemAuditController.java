package com.xsdq.polaris.console.controller.system;

import com.xsdq.polaris.application.audit.*;
import com.xsdq.polaris.common.response.PageResponse;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/system/audit")
public class SystemAuditController {
  private final AuditQueryService service;

  public SystemAuditController(AuditQueryService service) { this.service = service; }

  @GetMapping("/logins")
  public PageResponse<AuditLog> logins(@ModelAttribute AuditQuery query) {
    return PageResponse.of(service.page(true, query));
  }

  @AuditOperation
  @GetMapping("/logins/{id}")
  public Response<AuditLog.Detail> login(@PathVariable long id) {
    return Response.ok(service.detail(true, id));
  }

  @GetMapping("/operations")
  public PageResponse<AuditLog> operations(@ModelAttribute AuditQuery query) {
    return PageResponse.of(service.page(false, query));
  }

  @AuditOperation
  @GetMapping("/operations/{id}")
  public Response<AuditLog.Detail> operation(@PathVariable long id) {
    return Response.ok(service.detail(false, id));
  }
}
